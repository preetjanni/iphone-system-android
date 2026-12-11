//! iPhone System core logic (Rust), mirroring the AURA architecture:
//! pure logic lives here, Kotlin/Compose is the thin UI shell, JNI connects them.
//!
//! Logic owned by Rust:
//! - fuzzy search ranking for Spotlight / App Library
//! - App Store-look catalog data + filtering
//! - calculator expression evaluation

/// Fuzzy match score: higher is better, -1 = no match.
/// Exact > prefix > word-prefix > substring > subsequence.
pub fn search_score(query: &str, candidate: &str) -> i32 {
    let q = query.trim().to_lowercase();
    if q.is_empty() {
        return 0;
    }
    let c = candidate.to_lowercase();
    if c == q {
        return 1000;
    }
    if c.starts_with(&q) {
        return 800 - (c.len() as i32 - q.len() as i32).min(100);
    }
    for word in c.split(|ch: char| !ch.is_alphanumeric()) {
        if word.starts_with(&q) {
            return 600;
        }
    }
    if let Some(pos) = c.find(&q) {
        return 400 - (pos as i32).min(100);
    }
    // Subsequence match (letters in order).
    let mut chars = c.chars();
    for qc in q.chars() {
        match chars.by_ref().find(|&cc| cc == qc) {
            Some(_) => {}
            None => return -1,
        }
    }
    100
}

/// Rank newline-separated labels for a query.
/// Returns comma-separated indices of matching labels, best first.
pub fn rank_labels(query: &str, labels: &[&str]) -> Vec<usize> {
    let mut scored: Vec<(i32, usize)> = labels
        .iter()
        .enumerate()
        .map(|(i, l)| (search_score(query, l), i))
        .filter(|(s, _)| *s >= 0)
        .collect();
    scored.sort_by(|a, b| b.0.cmp(&a.0).then(a.1.cmp(&b.1)));
    scored.into_iter().map(|(_, i)| i).collect()
}

/// One store catalog entry: name|package|section|tagline
/// section: today | games | apps
pub fn store_catalog() -> Vec<&'static str> {
    vec![
        "WhatsApp Messenger|com.whatsapp|today|Simple, reliable messaging",
        "Instagram|com.instagram.android|today|Photos, reels and stories",
        "YouTube|com.google.android.youtube|today|Videos and music for everyone",
        "Spotify|com.spotify.music|today|Music and podcasts",
        "Telegram|org.telegram.messenger|apps|Fast, secure messaging",
        "Google Pay|com.google.android.apps.nbu.paisa.user|apps|Payments made simple",
        "PhonePe|com.phonepe.app|apps|UPI payments and recharges",
        "Flipkart|com.flipkart.android|apps|Online shopping",
        "Amazon India|in.amazon.mShop.android.shopping|apps|Shop millions of products",
        "Meesho|com.meesho.supply|apps|Online shopping at low prices",
        "Zomato|com.application.zomato|apps|Food delivery and dining",
        "Swiggy|in.swiggy.android|apps|Food and grocery delivery",
        "Google Maps|com.google.android.apps.maps|apps|Navigation and places",
        "Gmail|com.google.android.gm|apps|Email by Google",
        "Google Chrome|com.android.chrome|apps|Fast, secure browser",
        "Truecaller|com.truecaller|apps|Caller ID and spam block",
        "ShareChat|in.mohalla.sharechat|apps|Indian social network",
        "JioCinema|com.jio.media.ondemand|today|Movies, shows and live sports",
        "Hotstar|in.startv.hotstar|today|Disney+ Hotstar streaming",
        "MX Player|com.mxtech.videoplayer.ad|apps|Video player and OTT",
        "VLC|org.videolan.vlc|apps|Plays every video format",
        "Adobe Acrobat|com.adobe.reader|apps|PDF reader and editor",
        "Microsoft Word|com.microsoft.office.word|apps|Documents on the go",
        "Canva|com.canva.editor|apps|Design anything easily",
        "CapCut|com.lemon.lvoverseas|today|Video editor with effects",
        "Snapchat|com.snapchat.android|today|Camera, snaps and stories",
        "X (Twitter)|com.twitter.android|apps|News and conversations",
        "Facebook|com.facebook.katana|apps|Connect with friends",
        "LinkedIn|com.linkedin.android|apps|Professional network",
        "Zoom|us.zoom.videomeetings|apps|Video meetings",
        "BGMI|com.pubg.imobile|games|Battlegrounds Mobile India",
        "Free Fire MAX|com.dts.freefiremax|games|Battle royale action",
        "Candy Crush Saga|com.king.candycrushsaga|games|Match-3 puzzle fun",
        "Subway Surfers|com.kiloo.subwaysurf|games|Endless runner adventure",
        "Ludo King|com.ludo.king|games|Classic board game with friends",
        "8 Ball Pool|com.miniclip.eightballpool|games|Play pool with the world",
        "Asphalt Legends|com.gameloft.android.ANMP.GloftA9HM|games|Arcade racing",
        "Call of Duty Mobile|com.activision.callofduty.shooter|games|FPS action on mobile",
        "Temple Run 2|com.imangi.templerun2|games|Run from the demon monkeys",
        "Hill Climb Racing|com.fingersoft.hillclimb|games|Physics driving fun",
        "Dream11|com.dream11|games|Fantasy sports",
        "Chess.com|com.chess|games|Play chess online",
    ]
}

/// Calculator: evaluate + - * / % parentheses and decimals.
/// Returns the formatted result, or "Error".
pub fn eval_expr(expr: &str) -> String {
    let cleaned: String = expr
        .chars()
        .filter(|c| !c.is_whitespace())
        .map(|c| match c {
            '×' | 'x' => '*',
            '÷' => '/',
            '−' => '-',
            other => other,
        })
        .collect();
    if cleaned.is_empty() {
        return "0".to_string();
    }
    let bytes: Vec<char> = cleaned.chars().collect();
    let mut pos = 0usize;
    match parse_add(&bytes, &mut pos) {
        Some(v) if pos == bytes.len() => format_number(v),
        _ => "Error".to_string(),
    }
}

fn format_number(v: f64) -> String {
    if !v.is_finite() {
        return "Error".to_string();
    }
    if v == v.trunc() && v.abs() < 1e15 {
        return format!("{}", v as i64);
    }
    let s = format!("{:.10}", v);
    let s = s.trim_end_matches('0').trim_end_matches('.').to_string();
    s
}

fn parse_add(b: &[char], pos: &mut usize) -> Option<f64> {
    let mut v = parse_mul(b, pos)?;
    loop {
        match b.get(*pos) {
            Some('+') => {
                *pos += 1;
                v += parse_mul(b, pos)?;
            }
            Some('-') => {
                *pos += 1;
                v -= parse_mul(b, pos)?;
            }
            _ => return Some(v),
        }
    }
}

fn parse_mul(b: &[char], pos: &mut usize) -> Option<f64> {
    let mut v = parse_factor(b, pos)?;
    loop {
        match b.get(*pos) {
            Some('*') => {
                *pos += 1;
                v *= parse_factor(b, pos)?;
            }
            Some('/') => {
                *pos += 1;
                let d = parse_factor(b, pos)?;
                if d == 0.0 {
                    return None;
                }
                v /= d;
            }
            Some('%') => {
                *pos += 1;
                v /= 100.0;
            }
            _ => return Some(v),
        }
    }
}

fn parse_factor(b: &[char], pos: &mut usize) -> Option<f64> {
    match b.get(*pos) {
        Some('-') => {
            *pos += 1;
            Some(-parse_factor(b, pos)?)
        }
        Some('+') => {
            *pos += 1;
            parse_factor(b, pos)
        }
        Some('(') => {
            *pos += 1;
            let v = parse_add(b, pos)?;
            if b.get(*pos) == Some(&')') {
                *pos += 1;
                Some(v)
            } else {
                None
            }
        }
        _ => {
            let start = *pos;
            let mut seen_digit = false;
            let mut seen_dot = false;
            while let Some(&c) = b.get(*pos) {
                if c.is_ascii_digit() {
                    seen_digit = true;
                    *pos += 1;
                } else if c == '.' && !seen_dot {
                    seen_dot = true;
                    *pos += 1;
                } else {
                    break;
                }
            }
            if !seen_digit {
                return None;
            }
            b[start..*pos].iter().collect::<String>().parse::<f64>().ok()
        }
    }
}

pub fn core_version() -> &'static str {
    "iphone_core 1.0.0"
}

// ---------- JNI bridge (Kotlin: com.preetjani.iphonesystem.RustBridge) ----------
#[cfg(target_os = "android")]
mod jni_bridge {
    use super::*;
    use jni::objects::{JClass, JString};
    use jni::sys::jstring;
    use jni::JNIEnv;

    fn to_jstring(env: &mut JNIEnv, s: &str) -> jstring {
        match env.new_string(s) {
            Ok(js) => js.into_raw(),
            Err(_) => std::ptr::null_mut(),
        }
    }

    fn from_jstring(env: &mut JNIEnv, s: &JString) -> String {
        match env.get_string(s) {
            Ok(v) => v.into(),
            Err(_) => String::new(),
        }
    }

    #[no_mangle]
    pub extern "system" fn Java_com_preetjani_iphonesystem_RustBridge_nativeVersion(
        mut env: JNIEnv,
        _class: JClass,
    ) -> jstring {
        to_jstring(&mut env, core_version())
    }

    #[no_mangle]
    pub extern "system" fn Java_com_preetjani_iphonesystem_RustBridge_nativeRank(
        mut env: JNIEnv,
        _class: JClass,
        query: JString,
        labels: JString,
    ) -> jstring {
        let q = from_jstring(&mut env, &query);
        let joined = from_jstring(&mut env, &labels);
        let list: Vec<&str> = if joined.is_empty() {
            Vec::new()
        } else {
            joined.split('\n').collect()
        };
        let ranked = rank_labels(&q, &list);
        let out = ranked
            .iter()
            .map(|i| i.to_string())
            .collect::<Vec<_>>()
            .join(",");
        to_jstring(&mut env, &out)
    }

    #[no_mangle]
    pub extern "system" fn Java_com_preetjani_iphonesystem_RustBridge_nativeCatalog(
        mut env: JNIEnv,
        _class: JClass,
    ) -> jstring {
        to_jstring(&mut env, &store_catalog().join("\n"))
    }

    #[no_mangle]
    pub extern "system" fn Java_com_preetjani_iphonesystem_RustBridge_nativeEval(
        mut env: JNIEnv,
        _class: JClass,
        expr: JString,
    ) -> jstring {
        let e = from_jstring(&mut env, &expr);
        to_jstring(&mut env, &eval_expr(&e))
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn exact_match_scores_highest() {
        assert!(search_score("camera", "Camera") > search_score("camera", "Camera Roll"));
        assert_eq!(search_score("xyz", "Camera"), -1);
    }

    #[test]
    fn ranking_orders_best_first() {
        let labels = vec!["Photos", "Phone", "Settings", "PhonePe"];
        let ranked = rank_labels("phone", &labels);
        assert_eq!(ranked[0], 1);
        assert!(!ranked.contains(&2));
    }

    #[test]
    fn catalog_entries_well_formed() {
        for entry in store_catalog() {
            let parts: Vec<&str> = entry.split('|').collect();
            assert_eq!(parts.len(), 4, "bad entry: {entry}");
            assert!(parts[1].contains('.'), "bad package: {entry}");
            assert!(["today", "games", "apps"].contains(&parts[2]));
        }
    }

    #[test]
    fn calculator_basics() {
        assert_eq!(eval_expr("2+3*4"), "14");
        assert_eq!(eval_expr("(2+3)*4"), "20");
        assert_eq!(eval_expr("10/4"), "2.5");
        assert_eq!(eval_expr("50%"), "0.5");
        assert_eq!(eval_expr("1/0"), "Error");
        assert_eq!(eval_expr("2+"), "Error");
        assert_eq!(eval_expr("-5+5"), "0");
    }
}
