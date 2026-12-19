//! Syntax tokenizer ported from the original Kotlin implementation.
//! It uses `fancy-regex` so the same look-ahead rules work on Android and on the host.

use fancy_regex::Regex;
use std::cell::RefCell;
use std::collections::HashMap;

pub const COMMENT: u8 = 0;
pub const KEYWORD: u8 = 1;
pub const STRING: u8 = 2;
pub const NUMBER: u8 = 3;
pub const ANNOTATION: u8 = 4;
pub const TYPE: u8 = 5;
pub const FUNCTION: u8 = 6;
pub const TAG: u8 = 7;
pub const ATTRIBUTE: u8 = 8;
pub const PROPERTY: u8 = 9;
pub const HEADING: u8 = 10;
pub const LINK: u8 = 11;
pub const CODE: u8 = 12;
pub const VARIABLE: u8 = 13;
pub const PUNCTUATION: u8 = 14;

struct Rule {
    regex: Regex,
    kind: u8,
}

thread_local! {
    static CACHE: RefCell<HashMap<String, Vec<Rule>>> = RefCell::new(HashMap::new());
}

fn rule(pattern: &str, kind: u8) -> Rule {
    Rule {
        regex: Regex::new(pattern).expect("valid tokenizer regex"),
        kind,
    }
}

fn keywords(language: &str) -> &'static str {
    match language {
        "KOTLIN" => "package import class interface object fun val var if else when for while do return break continue try catch finally throw is in as by constructor init this super null true false sealed data enum open override private public protected internal abstract companion suspend inline lateinit const typealias where out vararg get set",
        "RUST" => "as async await break const continue crate dyn else enum extern false fn for if impl in let loop match mod move mut pub ref return self Self static struct super trait true type unsafe use where while",
        "JAVASCRIPT" => "async await break case catch class const continue debugger default delete do else export extends false finally for from function if import in instanceof let new null of return static super switch this throw true try typeof undefined var void while with yield",
        "TYPESCRIPT" => "async await break case catch class const continue debugger default delete do else export extends false finally for from function if import in instanceof let new null of return static super switch this throw true try typeof undefined var void while with yield as interface type enum implements private public protected readonly declare namespace abstract keyof infer number string boolean any unknown never",
        "PYTHON" => "and as assert async await break class continue def del elif else except False finally for from global if import in is lambda None nonlocal not or pass raise return True try while with yield self",
        "SHELL" => "if then else elif fi for while until do done case esac function in select time coproc echo export local readonly source alias unset return exit",
        "JSON" => "true false null",
        "TOML" => "true false",
        "YAML" => "true false null yes no on off",
        "JAVA" => "abstract assert boolean break byte case catch char class const continue default do double else enum extends final finally float for goto if implements import instanceof int interface long native new package private protected public return short static strictfp super switch synchronized this throw throws transient try void volatile while true false null var record sealed permits",
        "C" => "auto bool break case catch char class const constexpr continue default delete do double else enum explicit extern false float for friend if inline int long namespace new nullptr operator private protected public return short signed sizeof static struct switch template this throw true try typedef typename union unsigned using virtual void volatile while fn let mut impl trait pub use mod match",
        _ => "",
    }
}

fn line_comment(language: &str) -> Option<&'static str> {
    match language {
        "KOTLIN" | "RUST" | "JAVASCRIPT" | "TYPESCRIPT" | "JSON" | "JAVA" | "C" => Some("//"),
        "PYTHON" | "SHELL" | "TOML" | "YAML" => Some("#"),
        _ => None,
    }
}

fn block_comment(language: &str) -> bool {
    matches!(
        language,
        "KOTLIN" | "RUST" | "JAVASCRIPT" | "TYPESCRIPT" | "JSON" | "JAVA" | "C"
    )
}

fn keyword_rule(language: &str) -> Option<Rule> {
    let words = keywords(language);
    if words.is_empty() {
        return None;
    }
    let mut list: Vec<&str> = words.split_whitespace().collect();
    list.sort_by(|a, b| b.len().cmp(&a.len()));
    let pattern = list.join("|");
    Some(rule(&format!(r"\b(?:{})\b", pattern), KEYWORD))
}

fn generic_rules(language: &str) -> Vec<Rule> {
    let mut rules = Vec::new();
    if language == "JSON" {
        rules.push(rule(r#""(?:\\.|[^"\\\n])*"(?=\s*:)"#, PROPERTY));
        rules.push(rule(r#""(?:\\.|[^"\\\n])*""#, STRING));
    }
    if block_comment(language) {
        rules.push(rule(r"/\*[\s\S]*?\*/", COMMENT));
    }
    if let Some(marker) = line_comment(language) {
        rules.push(rule(&format!("{}[^\\n]*", marker), COMMENT));
    }
    if language != "JSON" {
        if language == "KOTLIN" || language == "PYTHON" {
            rules.push(rule(r#""""[\s\S]*?"""|'''[\s\S]*?'''"#, STRING));
        }
        let mut strings = String::from(r#""(?:\\.|[^"\\\n])*"|'(?:\\.|[^'\\\n])*'"#);
        if language == "JAVASCRIPT" || language == "TYPESCRIPT" {
            strings.push_str(r#"|`(?:\\.|[^`\\])*`"#);
        }
        rules.push(rule(&strings, STRING));
        if language == "SHELL" {
            rules.push(rule(r"\$\{?[A-Za-z_][A-Za-z0-9_]*\}?", VARIABLE));
        }
        if language == "KOTLIN" || language == "PYTHON" || language == "JAVA" {
            rules.push(rule(r"@[A-Za-z_][A-Za-z0-9_.]*", ANNOTATION));
        }
        if language == "KOTLIN" {
            rules.push(rule(r"\b[A-Z][A-Za-z0-9_]*(?=\s*\()", FUNCTION));
        }
    }
    if let Some(keyword) = keyword_rule(language) {
        rules.push(keyword);
    }
    rules.push(rule(
        r"\b(?:0[xX][0-9a-fA-F_]+|0[bB][01_]+|\d[\d_]*(?:\.\d[\d_]*)?(?:[eE][+-]?\d+)?[fFlLuU]*)\b",
        NUMBER,
    ));
    if language != "JSON" {
        rules.push(rule(r"\b[A-Za-z_][A-Za-z0-9_]*(?=\s*\()", FUNCTION));
        if language != "KOTLIN" {
            rules.push(rule(r"\b[A-Z][A-Za-z0-9_]*\b", TYPE));
        }
    }
    rules
}

fn html_rules() -> Vec<Rule> {
    vec![
        rule(r"<!--[\s\S]*?-->", COMMENT),
        rule(r"(?i)<!DOCTYPE[^>]*>", KEYWORD),
        rule(r"</?[A-Za-z][\w:.-]*", TAG),
        rule(r"[A-Za-z_:][\w:.-]*(?=\s*=)", ATTRIBUTE),
        rule(r#""[^"]*"|'[^']*'"#, STRING),
    ]
}

fn css_rules() -> Vec<Rule> {
    vec![
        rule(r"/\*[\s\S]*?\*/", COMMENT),
        rule(r#""[^"\n]*"|'[^'\n]*'"#, STRING),
        rule(r"@[A-Za-z-]+", KEYWORD),
        rule(r"#[0-9a-fA-F]{3,8}\b", NUMBER),
        rule(
            r"\b-?\d+(?:\.\d+)?(?:px|em|rem|%|vh|vw|vmin|vmax|s|ms|deg|fr|ch|ex)?\b",
            NUMBER,
        ),
        rule(r"!important\b", KEYWORD),
        rule(r"-{0,2}[A-Za-z][A-Za-z-]*(?=\s*:)", PROPERTY),
        rule(r"[.#][A-Za-z_][\w-]*", TAG),
    ]
}

fn markdown_rules() -> Vec<Rule> {
    vec![
        rule(r"```[\s\S]*?```", CODE),
        rule(r"(?m)^#{1,6}[^\n]*", HEADING),
        rule(r"(?m)^>.*$", COMMENT),
        rule(r"\[\s*[^\]\n]+\s*\]\([^)\n]+\)", LINK),
        rule(r"\*\*[^*\n]+\*\*|__[^_\n]+__", KEYWORD),
        rule(r"`[^`\n]+`", CODE),
        rule(r"(?m)^\s*(?:[-*+]|\d+\.)\s", PUNCTUATION),
    ]
}

fn rules_for(language: &str) -> Vec<Rule> {
    match language {
        "HTML" => html_rules(),
        "CSS" => css_rules(),
        "MARKDOWN" => markdown_rules(),
        "PLAIN_TEXT" => Vec::new(),
        _ => generic_rules(language),
    }
}

/// Tokenizes text and returns `(utf16_start, utf16_end, token_type)` triples.
/// Offsets match Kotlin/Java `String` indices so the Kotlin UI can use them directly.
pub fn tokenize(text: &str, language: &str) -> Vec<(usize, usize, u8)> {
    if text.is_empty() || language == "PLAIN_TEXT" {
        return Vec::new();
    }
    CACHE.with(|cache| {
        let mut cache = cache.borrow_mut();
        let rules = cache
            .entry(language.to_string())
            .or_insert_with(|| rules_for(language));
        if rules.is_empty() {
            return Vec::new();
        }
        let map = byte_to_utf16_map(text);
        let mut tokens: Vec<(usize, usize, u8)> = Vec::new();
        let mut position = 0usize;
        let length = text.len();
        while position < length {
            let mut best_start = length;
            let mut best_end = 0usize;
            let mut best_kind: Option<u8> = None;
            for rule in rules.iter() {
                let found = match rule.regex.find_from_pos(text, position) {
                    Ok(Some(m)) => m,
                    _ => continue,
                };
                let start = found.start();
                if start < position {
                    continue;
                }
                if start < best_start {
                    best_start = start;
                    best_end = found.end();
                    best_kind = Some(rule.kind);
                    if best_start == position {
                        break;
                    }
                }
            }
            let kind = match best_kind {
                Some(k) => k,
                None => break,
            };
            if best_end > best_start {
                let start_u16 = map[best_start];
                let end_u16 = map[best_end];
                if end_u16 > start_u16 {
                    tokens.push((start_u16, end_u16, kind));
                }
                position = best_end;
            } else {
                position = next_char_boundary(text, best_start);
            }
        }
        tokens
    })
}

fn next_char_boundary(text: &str, index: usize) -> usize {
    let mut next = index + 1;
    while next < text.len() && !text.is_char_boundary(next) {
        next += 1;
    }
    next.min(text.len())
}

fn byte_to_utf16_map(text: &str) -> Vec<usize> {
    let mut map = vec![0usize; text.len() + 1];
    let mut utf16 = 0usize;
    for (byte_index, ch) in text.char_indices() {
        let next_utf16 = utf16 + ch.len_utf16();
        for slot in &mut map[byte_index..byte_index + ch.len_utf8()] {
            *slot = utf16;
        }
        utf16 = next_utf16;
    }
    map[text.len()] = utf16;
    map
}

#[cfg(test)]
mod tests {
    use super::*;

    fn texts(text: &str, language: &str) -> Vec<(String, u8)> {
        tokenize(text, language)
            .into_iter()
            .map(|(start, end, kind)| (text.to_string()[start..end].to_string(), kind))
            .collect()
    }

    #[test]
    fn rust_marks_comments_keywords_and_strings() {
        let source = "fn main() {\n    // greet\n    let name = \"RSCode\";\n    let n = 42;\n}";
        let tokens = texts(source, "RUST");
        assert!(tokens.contains(&("fn".to_string(), KEYWORD)));
        assert!(tokens.contains(&("// greet".to_string(), COMMENT)));
        assert!(tokens.contains(&("\"RSCode\"".to_string(), STRING)));
        assert!(tokens.contains(&("42".to_string(), NUMBER)));
        assert!(tokens.contains(&("main".to_string(), FUNCTION)));
    }

    #[test]
    fn json_marks_property_names() {
        let source = r#"{"name": "RSCode", "count": 2, "ok": true}"#;
        let properties: Vec<String> = texts(source, "JSON")
            .into_iter()
            .filter(|(_, kind)| *kind == PROPERTY)
            .map(|(text, _)| text)
            .collect();
        assert_eq!(properties, vec!["\"name\"", "\"count\"", "\"ok\""]);
    }

    #[test]
    fn markdown_marks_headings_bold_and_code() {
        let source = "# Title\n\nSome **bold** and `code`.\n";
        let kinds: Vec<u8> = texts(source, "MARKDOWN").into_iter().map(|(_, k)| k).collect();
        assert!(kinds.contains(&HEADING));
        assert!(kinds.contains(&KEYWORD));
        assert!(kinds.contains(&CODE));
    }

    #[test]
    fn html_and_css_keep_language_specific_tokens() {
        let html = texts("<div class=\"card\">Hello</div>", "HTML");
        assert!(html.iter().any(|(_, k)| *k == TAG));
        assert!(html.iter().any(|(_, k)| *k == ATTRIBUTE));
        assert!(html.iter().any(|(_, k)| *k == STRING));

        let css = texts(".card { color: #f3632f; padding: 12px; }", "CSS");
        assert!(css.iter().any(|(_, k)| *k == PROPERTY));
        assert!(css.iter().any(|(_, k)| *k == NUMBER));
    }

    #[test]
    fn tokens_are_ordered_and_non_overlapping() {
        let source = "fn main() {\n    let message = \"hello // not a comment\";\n    /* block */\n    println!(\"{}\", 12);\n}";
        for language in ["RUST", "KOTLIN", "JAVASCRIPT", "PYTHON"] {
            let mut previous_end = 0usize;
            for (start, end, _) in tokenize(source, language) {
                assert!(start >= previous_end, "overlap in {language}");
                assert!(end > start, "empty token in {language}");
                assert!(end <= source.encode_utf16().count(), "out of range in {language}");
                previous_end = end;
            }
        }
    }

    #[test]
    fn plain_text_and_empty_input_produce_no_tokens() {
        assert!(tokenize("", "RUST").is_empty());
        assert!(tokenize("hello world", "PLAIN_TEXT").is_empty());
    }

    #[test]
    fn offsets_use_utf16_units_for_non_ascii_text() {
        let source = "// café 😀\nlet x = 1;";
        let tokens = tokenize(source, "RUST");
        let units: Vec<u16> = source.encode_utf16().collect();
        let decoded = |t: &(usize, usize, u8)| -> String {
            String::from_utf16(&units[t.0..t.1]).unwrap()
        };
        assert!(tokens.iter().any(|t| decoded(t) == "// café 😀" && t.2 == COMMENT));
        assert!(tokens.iter().any(|t| decoded(t) == "let" && t.2 == KEYWORD));
        assert!(tokens.iter().any(|t| decoded(t) == "1" && t.2 == NUMBER));
    }
}
