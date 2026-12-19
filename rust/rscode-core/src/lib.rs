//! RSCode core: JNI entry points for the Rust editing engine and tokenizer.
//!
//! Kotlin class: `com.rokartur.rscode.mobile.editor.RustCore`
//! Library name: `rscode_core`

mod engine;
mod tokenizer;

use engine::{EditResult, Units};
use jni::objects::{JObject, JString};
use jni::sys::{jboolean, jint, jintArray, jobjectArray, jstring};
use jni::JNIEnv;

const VERSION: &str = concat!("rscode-core ", env!("CARGO_PKG_VERSION"));

fn read_string(env: &mut JNIEnv, value: &JString) -> Option<String> {
    if value.is_null() {
        return None;
    }
    env.get_string(value).ok().map(|s| s.into())
}

fn read_units(mut env: &mut JNIEnv, value: &JString) -> Units {
    match read_string(&mut env, value) {
        Some(text) => engine::to_units(&text),
        None => Units::new(),
    }
}

fn new_jstring(env: &mut JNIEnv, value: &str) -> jstring {
    match env.new_string(value) {
        Ok(s) => s.into_raw(),
        Err(_) => std::ptr::null_mut(),
    }
}

fn string_array(env: &mut JNIEnv, values: &[String]) -> jobjectArray {
    let class = match env.find_class("java/lang/String") {
        Ok(c) => c,
        Err(_) => return std::ptr::null_mut(),
    };
    let array = match env.new_object_array(values.len() as i32, &class, JObject::null()) {
        Ok(a) => a,
        Err(_) => return std::ptr::null_mut(),
    };
    for (index, value) in values.iter().enumerate() {
        let item = match env.new_string(value) {
            Ok(s) => s,
            Err(_) => continue,
        };
        let _ = env.set_object_array_element(&array, index as i32, &item);
    }
    array.into_raw()
}

fn edit_array(env: &mut JNIEnv, result: &EditResult) -> jobjectArray {
    string_array(
        env,
        &[
            engine::from_units(&result.text),
            result.selection_start.to_string(),
            result.selection_end.to_string(),
            if result.changed { "1".into() } else { "0".into() },
        ],
    )
}

fn int_pair(env: &mut JNIEnv, range: Option<(usize, usize)>) -> jintArray {
    let range = match range {
        Some(r) => r,
        None => return std::ptr::null_mut(),
    };
    let values: [jint; 2] = [range.0 as jint, range.1 as jint];
    match env.new_int_array(2) {
        Ok(array) => {
            if env.set_int_array_region(&array, 0, &values).is_ok() {
                array.into_raw()
            } else {
                std::ptr::null_mut()
            }
        }
        Err(_) => std::ptr::null_mut(),
    }
}

fn bool_arg(value: jboolean) -> bool {
    value != 0
}

#[no_mangle]
pub extern "system" fn Java_com_rokartur_rscode_mobile_editor_RustCore_nativeVersion(
    mut env: JNIEnv,
    _this: JObject,
) -> jstring {
    new_jstring(&mut env, VERSION)
}

#[no_mangle]
pub extern "system" fn Java_com_rokartur_rscode_mobile_editor_RustCore_nativeTokenize(
    mut env: JNIEnv,
    _this: JObject,
    text: JString,
    language: JString,
) -> jintArray {
    let source = match read_string(&mut env, &text) {
        Some(s) => s,
        None => return std::ptr::null_mut(),
    };
    let language = read_string(&mut env, &language).unwrap_or_default();
    let tokens = tokenizer::tokenize(&source, &language);
    let mut flat: Vec<jint> = Vec::with_capacity(tokens.len() * 3);
    for (start, end, kind) in tokens {
        flat.push(start as jint);
        flat.push(end as jint);
        flat.push(kind as jint);
    }
    match env.new_int_array(flat.len() as i32) {
        Ok(array) => {
            if env.set_int_array_region(&array, 0, &flat).is_ok() {
                array.into_raw()
            } else {
                std::ptr::null_mut()
            }
        }
        Err(_) => std::ptr::null_mut(),
    }
}

#[no_mangle]
pub extern "system" fn Java_com_rokartur_rscode_mobile_editor_RustCore_nativeCountMatches(
    mut env: JNIEnv,
    _this: JObject,
    text: JString,
    query: JString,
    match_case: jboolean,
) -> jint {
    let text = read_units(&mut env, &text);
    let query = read_units(&mut env, &query);
    engine::count_matches(&text, &query, bool_arg(match_case)) as jint
}

#[no_mangle]
pub extern "system" fn Java_com_rokartur_rscode_mobile_editor_RustCore_nativeFindFrom(
    mut env: JNIEnv,
    _this: JObject,
    text: JString,
    query: JString,
    from: jint,
    match_case: jboolean,
) -> jintArray {
    let text = read_units(&mut env, &text);
    let query = read_units(&mut env, &query);
    let from = if from < 0 { 0 } else { from as usize };
    int_pair(
        &mut env,
        engine::find_from(&text, &query, from, bool_arg(match_case)),
    )
}

#[no_mangle]
pub extern "system" fn Java_com_rokartur_rscode_mobile_editor_RustCore_nativeFindPrevious(
    mut env: JNIEnv,
    _this: JObject,
    text: JString,
    query: JString,
    before: jint,
    match_case: jboolean,
) -> jintArray {
    let text = read_units(&mut env, &text);
    let query = read_units(&mut env, &query);
    let before = if before < 0 { 0 } else { before as usize };
    int_pair(
        &mut env,
        engine::find_previous(&text, &query, before, bool_arg(match_case)),
    )
}

#[no_mangle]
pub extern "system" fn Java_com_rokartur_rscode_mobile_editor_RustCore_nativeReplaceAll(
    mut env: JNIEnv,
    _this: JObject,
    text: JString,
    query: JString,
    replacement: JString,
    match_case: jboolean,
) -> jobjectArray {
    let text = read_units(&mut env, &text);
    let query = read_units(&mut env, &query);
    let replacement = read_units(&mut env, &replacement);
    let (updated, count) = engine::replace_all(&text, &query, &replacement, bool_arg(match_case));
    string_array(&mut env, &[engine::from_units(&updated), count.to_string()])
}

#[no_mangle]
pub extern "system" fn Java_com_rokartur_rscode_mobile_editor_RustCore_nativeReplaceNext(
    mut env: JNIEnv,
    _this: JObject,
    text: JString,
    query: JString,
    replacement: JString,
    from: jint,
    match_case: jboolean,
) -> jobjectArray {
    let text = read_units(&mut env, &text);
    let query = read_units(&mut env, &query);
    let replacement = read_units(&mut env, &replacement);
    let from = if from < 0 { 0 } else { from as usize };
    match engine::replace_next(&text, &query, &replacement, from, bool_arg(match_case)) {
        Some(result) => string_array(
            &mut env,
            &[
                engine::from_units(&result.text),
                result.cursor.to_string(),
                result.range_start.to_string(),
                result.range_end.to_string(),
            ],
        ),
        None => std::ptr::null_mut(),
    }
}

#[no_mangle]
pub extern "system" fn Java_com_rokartur_rscode_mobile_editor_RustCore_nativeToggleLineComment(
    mut env: JNIEnv,
    _this: JObject,
    text: JString,
    selection_start: jint,
    selection_end: jint,
    comment: JString,
) -> jobjectArray {
    let text = read_units(&mut env, &text);
    let comment = read_units(&mut env, &comment);
    let start = if selection_start < 0 { 0 } else { selection_start as usize };
    let end = if selection_end < 0 { 0 } else { selection_end as usize };
    let result = engine::toggle_line_comment(&text, start, end, &comment);
    edit_array(&mut env, &result)
}

#[no_mangle]
pub extern "system" fn Java_com_rokartur_rscode_mobile_editor_RustCore_nativeDuplicateLines(
    mut env: JNIEnv,
    _this: JObject,
    text: JString,
    selection_start: jint,
    selection_end: jint,
) -> jobjectArray {
    let text = read_units(&mut env, &text);
    let start = if selection_start < 0 { 0 } else { selection_start as usize };
    let end = if selection_end < 0 { 0 } else { selection_end as usize };
    let result = engine::duplicate_lines(&text, start, end);
    edit_array(&mut env, &result)
}

#[no_mangle]
pub extern "system" fn Java_com_rokartur_rscode_mobile_editor_RustCore_nativeIndentLines(
    mut env: JNIEnv,
    _this: JObject,
    text: JString,
    selection_start: jint,
    selection_end: jint,
    unit: JString,
    add: jboolean,
) -> jobjectArray {
    let text = read_units(&mut env, &text);
    let unit = read_units(&mut env, &unit);
    let start = if selection_start < 0 { 0 } else { selection_start as usize };
    let end = if selection_end < 0 { 0 } else { selection_end as usize };
    let result = engine::indent_lines(&text, start, end, &unit, bool_arg(add));
    edit_array(&mut env, &result)
}

#[no_mangle]
pub extern "system" fn Java_com_rokartur_rscode_mobile_editor_RustCore_nativeApplyTyping(
    mut env: JNIEnv,
    _this: JObject,
    old_text: JString,
    new_text: JString,
    selection_start: jint,
    selection_end: jint,
    language: JString,
    tab_size: jint,
    auto_close_brackets: jboolean,
) -> jobjectArray {
    let old_units = read_units(&mut env, &old_text);
    let new_units = read_units(&mut env, &new_text);
    let language = read_string(&mut env, &language).unwrap_or_default();
    let start = if selection_start < 0 { 0 } else { selection_start as usize };
    let end = if selection_end < 0 { 0 } else { selection_end as usize };
    let tab_size = if tab_size < 0 { 0 } else { tab_size as usize };
    let result = engine::apply_typing(
        &old_units,
        &new_units,
        start,
        end,
        &language,
        tab_size,
        bool_arg(auto_close_brackets),
    );
    edit_array(&mut env, &result)
}

#[no_mangle]
pub extern "system" fn Java_com_rokartur_rscode_mobile_editor_RustCore_nativeLineIndentAt(
    mut env: JNIEnv,
    _this: JObject,
    text: JString,
    offset: jint,
) -> jstring {
    let text = read_units(&mut env, &text);
    let offset = if offset < 0 { 0 } else { offset as usize };
    let indent = engine::line_indent_at(&text, offset);
    new_jstring(&mut env, &engine::from_units(&indent))
}
