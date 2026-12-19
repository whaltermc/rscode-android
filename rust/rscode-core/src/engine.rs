//! Text editing engine for RSCode for Android.
//!
//! All indices are UTF-16 code units, the same indexing that Kotlin and Java
//! strings use, so selections and cursors cross the JNI bridge without changes.

pub type Units = Vec<u16>;

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct EditResult {
    pub text: Units,
    pub selection_start: usize,
    pub selection_end: usize,
    pub changed: bool,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct ReplaceNextResult {
    pub text: Units,
    pub cursor: usize,
    pub range_start: usize,
    pub range_end: usize,
}

pub fn to_units(text: &str) -> Units {
    text.encode_utf16().collect()
}

pub fn from_units(units: &[u16]) -> String {
    String::from_utf16_lossy(units)
}

fn eq_at(text: &[u16], index: usize, query: &[u16], match_case: bool) -> bool {
    if index + query.len() > text.len() {
        return false;
    }
    let hay = &text[index..index + query.len()];
    if match_case {
        hay == query
    } else {
        hay.iter()
            .zip(query.iter())
            .all(|(a, b)| lower(*a) == lower(*b))
    }
}

fn lower(unit: u16) -> u16 {
    if unit < 128 {
        (unit as u8).to_ascii_lowercase() as u16
    } else {
        unit
    }
}

fn is_blank(units: &[u16]) -> bool {
    units.iter().all(|&u| {
        char::from_u32(u as u32)
            .map(|c| c.is_whitespace())
            .unwrap_or(false)
    })
}

fn is_space_unit(unit: u16) -> bool {
    char::from_u32(unit as u32)
        .map(|c| c.is_whitespace())
        .unwrap_or(false)
}

fn starts_with(units: &[u16], prefix: &[u16]) -> bool {
    units.len() >= prefix.len() && &units[..prefix.len()] == prefix
}

pub fn find_from(text: &[u16], query: &[u16], from: usize, match_case: bool) -> Option<(usize, usize)> {
    if query.is_empty() || query.len() > text.len() {
        return None;
    }
    let start = from.min(text.len());
    if start + query.len() > text.len() {
        return None;
    }
    for index in start..=(text.len() - query.len()) {
        if eq_at(text, index, query, match_case) {
            return Some((index, index + query.len()));
        }
    }
    None
}

pub fn find_next(text: &[u16], query: &[u16], from: usize, match_case: bool) -> Option<(usize, usize)> {
    if query.is_empty() {
        return None;
    }
    let start = from.min(text.len());
    if let Some(found) = find_from(text, query, start, match_case) {
        return Some(found);
    }
    if start > 0 {
        if let Some(found) = find_from(text, query, 0, match_case) {
            if found.0 < start {
                return Some(found);
            }
        }
    }
    None
}

pub fn find_previous(text: &[u16], query: &[u16], before: usize, match_case: bool) -> Option<(usize, usize)> {
    if query.is_empty() || text.is_empty() || query.len() > text.len() {
        return None;
    }
    let last_start = text.len() - query.len();
    let before = before as isize;
    let start = (before - 1).min(text.len() as isize - 1);
    if start >= 0 {
        let high = (start as usize).min(last_start);
        for index in (0..=high).rev() {
            if eq_at(text, index, query, match_case) {
                return Some((index, index + query.len()));
            }
        }
    }
    for index in (0..=last_start).rev() {
        if eq_at(text, index, query, match_case) {
            return Some((index, index + query.len()));
        }
    }
    None
}

pub fn count_matches(text: &[u16], query: &[u16], match_case: bool) -> i32 {
    if query.is_empty() {
        return 0;
    }
    let mut count = 0;
    let mut from = 0usize;
    while from + query.len() <= text.len() {
        match find_from(text, query, from, match_case) {
            Some((index, _)) => {
                count += 1;
                from = index + query.len().max(1);
            }
            None => break,
        }
    }
    count
}

pub fn replace_all(text: &[u16], query: &[u16], replacement: &[u16], match_case: bool) -> (Units, i32) {
    if query.is_empty() {
        return (text.to_vec(), 0);
    }
    let mut output: Units = Vec::with_capacity(text.len());
    let mut from = 0usize;
    let mut count = 0;
    while from <= text.len() {
        match find_from(text, query, from, match_case) {
            Some((index, end)) => {
                output.extend_from_slice(&text[from..index]);
                output.extend_from_slice(replacement);
                from = end;
                count += 1;
            }
            None => {
                output.extend_from_slice(&text[from..]);
                break;
            }
        }
    }
    (output, count)
}

pub fn replace_next(
    text: &[u16],
    query: &[u16],
    replacement: &[u16],
    from: usize,
    match_case: bool,
) -> Option<ReplaceNextResult> {
    let (start, end) = find_next(text, query, from, match_case)?;
    let mut updated: Units = Vec::with_capacity(text.len() - (end - start) + replacement.len());
    updated.extend_from_slice(&text[..start]);
    updated.extend_from_slice(replacement);
    updated.extend_from_slice(&text[end..]);
    Some(ReplaceNextResult {
        text: updated,
        cursor: start + replacement.len(),
        range_start: start,
        range_end: end,
    })
}

fn line_start(text: &[u16], index: usize) -> usize {
    if index == 0 {
        return 0;
    }
    let mut cursor = index.min(text.len());
    while cursor > 0 {
        cursor -= 1;
        if text[cursor] == '\n' as u16 {
            return cursor + 1;
        }
    }
    0
}

fn block_end_including_line(text: &[u16], start: usize, end: usize) -> usize {
    let newline_unit = '\n' as u16;
    let effective_end = if end > start && text.get(end - 1) == Some(&newline_unit) {
        end - 1
    } else {
        end
    };
    let from = effective_end.min(text.len());
    match text[from..].iter().position(|&u| u == newline_unit) {
        Some(offset) => from + offset,
        None => text.len(),
    }
}

fn sane_range(text: &[u16], selection_start: usize, selection_end: usize) -> (usize, usize) {
    let start = selection_start.min(text.len());
    let end = selection_end.max(start).min(text.len());
    (start, end)
}

pub fn toggle_line_comment(
    text: &[u16],
    selection_start: usize,
    selection_end: usize,
    comment: &[u16],
) -> EditResult {
    if comment.is_empty() {
        return EditResult {
            text: text.to_vec(),
            selection_start,
            selection_end,
            changed: false,
        };
    }
    let (start, end) = sane_range(text, selection_start, selection_end);
    let block_start = line_start(text, start);
    let block_end = block_end_including_line(text, start, end);
    let block = &text[block_start..block_end];
    let lines: Vec<&[u16]> = block.split(|&u| u == '\n' as u16).collect();
    if lines.iter().all(|line| is_blank(line)) {
        return EditResult {
            text: text.to_vec(),
            selection_start,
            selection_end,
            changed: false,
        };
    }
    let all_commented = lines
        .iter()
        .filter(|line| !is_blank(line))
        .all(|line| starts_with(trim_start(line), comment));

    let mut new_lines: Vec<Units> = Vec::with_capacity(lines.len());
    for line in lines.iter() {
        if is_blank(line) {
            new_lines.push(line.to_vec());
            continue;
        }
        let mut indent_len = 0;
        while indent_len < line.len() && (line[indent_len] == ' ' as u16 || line[indent_len] == '\t' as u16) {
            indent_len += 1;
        }
        let indent = &line[..indent_len];
        let rest = &line[indent_len..];
        let mut updated: Units = Vec::new();
        updated.extend_from_slice(indent);
        if all_commented {
            let mut after = if starts_with(rest, comment) {
                &rest[comment.len()..]
            } else {
                rest
            };
            if after.first() == Some(&(' ' as u16)) {
                after = &after[1..];
            }
            updated.extend_from_slice(after);
        } else {
            updated.extend_from_slice(comment);
            updated.push(' ' as u16);
            updated.extend_from_slice(rest);
        }
        new_lines.push(updated);
    }

    let mut new_block: Units = Vec::new();
    for (index, line) in new_lines.iter().enumerate() {
        if index > 0 {
            new_block.push('\n' as u16);
        }
        new_block.extend_from_slice(line);
    }

    let mut new_text: Units = Vec::with_capacity(text.len() + new_block.len());
    new_text.extend_from_slice(&text[..block_start]);
    new_text.extend_from_slice(&new_block);
    new_text.extend_from_slice(&text[block_end..]);
    EditResult {
        text: new_text,
        selection_start: block_start,
        selection_end: block_start + new_block.len(),
        changed: true,
    }
}

fn trim_start(line: &[u16]) -> &[u16] {
    let mut index = 0;
    while index < line.len() && is_space_unit(line[index]) {
        index += 1;
    }
    &line[index..]
}

pub fn duplicate_lines(text: &[u16], selection_start: usize, selection_end: usize) -> EditResult {
    let (start, end) = sane_range(text, selection_start, selection_end);
    let block_start = line_start(text, start);
    let block_end = block_end_including_line(text, start, end);
    let mut insertion: Units = Vec::with_capacity(block_end - block_start + 1);
    insertion.push('\n' as u16);
    insertion.extend_from_slice(&text[block_start..block_end]);

    let mut new_text: Units = Vec::with_capacity(text.len() + insertion.len());
    new_text.extend_from_slice(&text[..block_end]);
    new_text.extend_from_slice(&insertion);
    new_text.extend_from_slice(&text[block_end..]);
    let delta = insertion.len();
    EditResult {
        text: new_text,
        selection_start: start + delta,
        selection_end: end + delta,
        changed: true,
    }
}

pub fn line_indent_at(text: &[u16], offset: usize) -> Units {
    let safe = offset.min(text.len());
    let start = line_start(text, safe);
    let mut end = start;
    while end < text.len() && (text[end] == ' ' as u16 || text[end] == '\t' as u16) {
        end += 1;
    }
    text[start..end].to_vec()
}

fn is_closing(unit: u16) -> bool {
    matches!(unit as u8 as char, ')' | ']' | '}' | '"' | '\'' | '`') && unit < 128
}

fn closing_for(unit: u16) -> Option<u16> {
    if unit >= 128 {
        return None;
    }
    match unit as u8 as char {
        '(' => Some(')' as u16),
        '[' => Some(']' as u16),
        '{' => Some('}' as u16),
        '"' => Some('"' as u16),
        '\'' => Some('\'' as u16),
        '`' => Some('`' as u16),
        _ => None,
    }
}

fn allows_pair(next: Option<u16>) -> bool {
    match next {
        None => true,
        Some(unit) => {
            if is_space_unit(unit) {
                return true;
            }
            unit < 128 && matches!(unit as u8 as char, ')' | ']' | '}' | ',' | ';' | ':')
        }
    }
}

pub fn apply_typing(
    old_text: &[u16],
    new_text: &[u16],
    selection_start: usize,
    selection_end: usize,
    language: &str,
    tab_size: usize,
    auto_close_brackets: bool,
) -> EditResult {
    let start = selection_start.min(new_text.len());
    let end = selection_end.max(start).min(new_text.len());
    let raw = EditResult {
        text: new_text.to_vec(),
        selection_start: start,
        selection_end: end,
        changed: new_text != old_text,
    };
    if start != end || new_text.len() != old_text.len() + 1 {
        return raw;
    }
    if start == 0 {
        return raw;
    }
    let inserted_at = start - 1;
    if inserted_at >= new_text.len() {
        return raw;
    }
    if new_text[..inserted_at] != old_text[..inserted_at] {
        return raw;
    }
    if new_text[inserted_at + 1..] != old_text[inserted_at..] {
        return raw;
    }

    let inserted = new_text[inserted_at];
    let next = old_text.get(inserted_at).copied();

    if next == Some(inserted) && is_closing(inserted) {
        return EditResult {
            text: old_text.to_vec(),
            selection_start: inserted_at + 1,
            selection_end: inserted_at + 1,
            changed: false,
        };
    }

    if auto_close_brackets {
        if let Some(closing) = closing_for(inserted) {
            if allows_pair(next) {
                let mut paired: Units = Vec::with_capacity(new_text.len() + 1);
                paired.extend_from_slice(&new_text[..inserted_at + 1]);
                paired.push(closing);
                paired.extend_from_slice(&new_text[inserted_at + 1..]);
                return EditResult {
                    text: paired,
                    selection_start: inserted_at + 1,
                    selection_end: inserted_at + 1,
                    changed: true,
                };
            }
        }
    }

    if inserted == '\n' as u16 && language != "MARKDOWN" {
        let indent = line_indent_at(old_text, inserted_at);
        let previous = if inserted_at > 0 {
            old_text.get(inserted_at - 1).copied()
        } else {
            None
        };
        let extra_count = match previous {
            Some(unit)
                if unit < 128 && matches!(unit as u8 as char, '{' | '[' | '(' | ':') =>
            {
                tab_size.max(1)
            }
            _ => 0,
        };
        if !indent.is_empty() || extra_count > 0 {
            let mut updated: Units =
                Vec::with_capacity(new_text.len() + indent.len() + extra_count);
            updated.extend_from_slice(&new_text[..inserted_at + 1]);
            updated.extend_from_slice(&indent);
            for _ in 0..extra_count {
                updated.push(' ' as u16);
            }
            updated.extend_from_slice(&new_text[inserted_at + 1..]);
            let cursor = inserted_at + 1 + indent.len() + extra_count;
            return EditResult {
                text: updated,
                selection_start: cursor,
                selection_end: cursor,
                changed: true,
            };
        }
    }
    raw
}

pub fn indent_lines(
    text: &[u16],
    selection_start: usize,
    selection_end: usize,
    unit: &[u16],
    add: bool,
) -> EditResult {
    let (start, end) = sane_range(text, selection_start, selection_end);
    let block_start = line_start(text, start);
    let block_end = block_end_including_line(text, start, end);
    let block = &text[block_start..block_end];
    let lines: Vec<&[u16]> = block.split(|&u| u == '\n' as u16).collect();
    let mut new_lines: Vec<Units> = Vec::with_capacity(lines.len());
    for line in lines {
        if is_blank(line) {
            new_lines.push(line.to_vec());
        } else if add {
            let mut updated = Vec::with_capacity(unit.len() + line.len());
            updated.extend_from_slice(unit);
            updated.extend_from_slice(line);
            new_lines.push(updated);
        } else {
            let mut remove = 0usize;
            if line.first() == Some(&('\t' as u16)) {
                remove = 1;
            } else {
                while remove < unit.len() && remove < line.len() && line[remove] == ' ' as u16 {
                    remove += 1;
                }
            }
            new_lines.push(line[remove..].to_vec());
        }
    }
    let mut new_block: Units = Vec::new();
    for (index, line) in new_lines.iter().enumerate() {
        if index > 0 {
            new_block.push('\n' as u16);
        }
        new_block.extend_from_slice(line);
    }
    let mut new_text: Units = Vec::with_capacity(text.len() + new_block.len());
    new_text.extend_from_slice(&text[..block_start]);
    new_text.extend_from_slice(&new_block);
    new_text.extend_from_slice(&text[block_end..]);
    EditResult {
        text: new_text,
        selection_start: block_start,
        selection_end: block_start + new_block.len(),
        changed: new_block != block,
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    fn u(text: &str) -> Units {
        to_units(text)
    }

    fn text_of(result: &EditResult) -> String {
        from_units(&result.text)
    }

    #[test]
    fn find_next_wraps_and_respects_case() {
        let text = u("alpha beta alpha");
        assert_eq!(find_next(&text, &u("alpha"), 12, true), Some((0, 5)));
        let mixed = u("Todo todo TODO");
        assert_eq!(find_next(&mixed, &u("todo"), 0, false), Some((0, 4)));
        assert_eq!(find_next(&mixed, &u("todo"), 0, true), Some((5, 9)));
        assert_eq!(find_next(&mixed, &u("todo"), 6, true), Some((5, 9)));
        assert_eq!(find_next(&u(""), &u("x"), 0, true), None);
    }

    #[test]
    fn find_previous_moves_backwards_and_wraps() {
        let text = u("one two one two");
        assert_eq!(find_previous(&text, &u("one"), 4, true), Some((0, 3)));
        assert_eq!(find_previous(&text, &u("one"), 0, true), Some((8, 11)));
        assert_eq!(find_previous(&u(""), &u("one"), 0, true), None);
    }

    #[test]
    fn count_and_replace_all_work() {
        let text = u("a-b-a-A");
        assert_eq!(count_matches(&text, &u("a"), false), 3);
        let (result, count) = replace_all(&text, &u("a"), &u("xy"), true);
        assert_eq!(count, 2);
        assert_eq!(from_units(&result), "xy-b-xy-A");
        let (none, zero) = replace_all(&u("abc"), &u("z"), &u("x"), true);
        assert_eq!(zero, 0);
        assert_eq!(from_units(&none), "abc");
    }

    #[test]
    fn replace_next_returns_new_cursor() {
        let text = u("foo bar foo");
        let result = replace_next(&text, &u("foo"), &u("baz"), 5, true).unwrap();
        assert_eq!(from_units(&result.text), "foo bar baz");
        assert_eq!(result.cursor, 11);
        assert_eq!((result.range_start, result.range_end), (8, 11));
        assert!(replace_next(&u("foo"), &u("zzz"), &u("x"), 0, true).is_none());
    }

    #[test]
    fn toggle_comment_adds_and_removes_prefixes() {
        let text = u("fun main() {\n    println(1)\n}\n");
        let added = toggle_line_comment(&text, 0, text.len(), &u("//"));
        assert!(added.changed);
        assert_eq!(text_of(&added), "// fun main() {\n    // println(1)\n// }\n");
        let removed = toggle_line_comment(&added.text, 0, added.text.len(), &u("//"));
        assert_eq!(text_of(&removed), from_units(&text));
        assert!(!toggle_line_comment(&text, 0, 3, &u("")).changed);

        let indented = u("alpha\n    beta\n");
        let hash_added = toggle_line_comment(&indented, 0, indented.len(), &u("#"));
        assert_eq!(text_of(&hash_added), "# alpha\n    # beta\n");
        let hash_removed = toggle_line_comment(&hash_added.text, 0, hash_added.text.len(), &u("#"));
        assert_eq!(text_of(&hash_removed), "alpha\n    beta\n");
    }

    #[test]
    fn duplicate_lines_copies_block_and_moves_selection() {
        let text = u("one\ntwo\nthree");
        let result = duplicate_lines(&text, 4, 5);
        assert_eq!(text_of(&result), "one\ntwo\ntwo\nthree");
        assert_eq!((result.selection_start, result.selection_end), (8, 9));
        let at_end = duplicate_lines(&u("last"), 0, 0);
        assert_eq!(text_of(&at_end), "last\nlast");
    }

    #[test]
    fn typing_auto_closes_and_skips_brackets() {
        let empty = u("");
        let paren = apply_typing(&empty, &u("("), 1, 1, "KOTLIN", 4, true);
        assert_eq!(text_of(&paren), "()");
        assert_eq!((paren.selection_start, paren.selection_end), (1, 1));

        let quote = apply_typing(&u("val name = "), &u("val name = \""), 12, 12, "KOTLIN", 4, true);
        assert_eq!(text_of(&quote), "val name = \"\"");
        assert_eq!(quote.selection_start, 12);

        let disabled = apply_typing(&empty, &u("("), 1, 1, "KOTLIN", 4, false);
        assert_eq!(text_of(&disabled), "(");

        let existing = u("()");
        let skipped = apply_typing(&existing, &u("())"), 2, 2, "KOTLIN", 4, true);
        assert_eq!(text_of(&skipped), "()");
        assert_eq!((skipped.selection_start, skipped.selection_end), (2, 2));
        assert!(!skipped.changed);
    }

    #[test]
    fn typing_keeps_indent_inside_blocks() {
        let old = u("fun main() {");
        let typed = u(&format!("{}\n", from_units(&old)));
        let result = apply_typing(&old, &typed, old.len() + 1, old.len() + 1, "KOTLIN", 4, true);
        assert_eq!(text_of(&result), "fun main() {\n    ");
        assert_eq!(result.selection_start, result.text.len());

        let nested = u("    if (ready) {");
        let nested_typed = u("    if (ready) {\n");
        let nested_result = apply_typing(&nested, &nested_typed, nested.len() + 1, nested.len() + 1, "KOTLIN", 2, true);
        assert_eq!(text_of(&nested_result), "    if (ready) {\n      ");

        let plain = u("plain line");
        let plain_typed = u("plain line\n");
        let plain_result = apply_typing(&plain, &plain_typed, plain.len() + 1, plain.len() + 1, "KOTLIN", 4, true);
        assert_eq!(text_of(&plain_result), "plain line\n");

        let markdown = u("line");
        let markdown_typed = u("line\n");
        let markdown_result = apply_typing(&markdown, &markdown_typed, markdown.len() + 1, markdown.len() + 1, "MARKDOWN", 4, true);
        assert_eq!(text_of(&markdown_result), "line\n");
    }

    #[test]
    fn indent_lines_adds_and_removes_one_unit() {
        let text = u("a\n  b\nc");
        let added = indent_lines(&text, 0, text.len(), &u("    "), true);
        assert_eq!(text_of(&added), "    a\n      b\n    c");
        let removed = indent_lines(&added.text, added.selection_start, added.selection_end, &u("    "), false);
        assert_eq!(text_of(&removed), "a\n  b\nc");
    }

    #[test]
    fn line_indent_reads_leading_whitespace() {
        let text = u("root\n\t  nested");
        assert_eq!(from_units(&line_indent_at(&text, 2)), "");
        assert_eq!(from_units(&line_indent_at(&text, 8)), "\t  ");
        assert_eq!(from_units(&line_indent_at(&text, text.len())), "\t  ");
    }
}
