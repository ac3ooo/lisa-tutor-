package com.example.data.model

data class DemoTurn(
    val id: String,
    val label: String,
    val subtitle: String,
    val targetLanguage: String,
    val userPrompt: String,
    val json: String
)

object DemoTurnsCatalog {
    val samples: List<DemoTurn> = listOf(
        DemoTurn(
            id = "ja_hinglish",
            label = "Japanese",
            subtitle = "Hinglish",
            targetLanguage = "Japanese",
            userPrompt = "Cafe mein ek coffee order karni hai",
            json = """
{
  "schema_version": "2.0",
  "target_language": "Japanese",
  "explanation_language": "Hinglish",
  "tutor_reply": {
    "text": "コーヒーを一つお願いします。",
    "phonetic_script": "こーひーをひとつおねがいします。",
    "romanized": "Kōhī o hitotsu onegai shimasu.",
    "meaning": "Ek coffee please.",
    "politeness_level": "polite",
    "politeness_variants": {
      "casual": {
        "text": "コーヒー一つ。",
        "romanized": "Kōhī hitotsu.",
        "when_to_use": "Dost ya bahut familiar jagah jahan formal tone zaroori na ho."
      },
      "polite": {
        "text": "コーヒーを一つお願いします。",
        "romanized": "Kōhī o hitotsu onegai shimasu.",
        "when_to_use": "Cafe, restaurant, ya normal daily interactions ke liye best default."
      },
      "formal": {
        "text": "コーヒーを一ついただけますでしょうか。",
        "romanized": "Kōhī o hitotsu itadakemasu deshō ka.",
        "when_to_use": "Upscale dining, clients, ya business hospitality ke dauran."
      }
    }
  },
  "suggested_replies": [
    {
      "style": "polite",
      "text": "ホットでお願いします。",
      "romanized": "Hotto de onegai shimasu.",
      "meaning": "Hot chahiye, please."
    },
    {
      "style": "casual",
      "text": "アイスがいい。",
      "romanized": "Aisu ga ii.",
      "meaning": "Cold/iced chalega."
    },
    {
      "style": "short",
      "text": "これで。",
      "romanized": "Kore de.",
      "meaning": "Bas yahi."
    }
  ],
  "word_breakdown": [
    {
      "word": "コーヒー",
      "reading": "こーひー",
      "romanized": "kōhī",
      "meaning": "Coffee",
      "pos": "noun",
      "pitch_accent": {
        "pattern": "0 (Heiban)",
        "mora_contour": ["L", "H", "H", "H"],
        "note": "Pehla mora low, baaki flat high."
      },
      "usage_note": "Katakana loanword hai; cafe ya vending machine dono jagah kaam aata hai."
    },
    {
      "word": "を",
      "reading": "を",
      "romanized": "o",
      "meaning": "Object marker (jo order/action receive kare)",
      "pos": "particle",
      "pitch_accent": {
        "pattern": "particle",
        "mora_contour": ["L"],
        "note": "Bolne mein aksar 'o' ki tarah soft judta hai."
      },
      "usage_note": "Likhte mein を, bolte mein o; casual speech mein kabhi-kabhi drop bhi ho jata hai."
    },
    {
      "word": "一つ",
      "reading": "ひとつ",
      "romanized": "hitotsu",
      "meaning": "Ek piece / ek unit",
      "pos": "counter",
      "pitch_accent": {
        "pattern": "2 (Atamadaka)",
        "mora_contour": ["H", "L", "L"],
        "note": "Shuruat high, phir turant drop."
      },
      "usage_note": "General counting ke liye safe; cups ke liye 'ippai' bhi bol sakte hain."
    },
    {
      "word": "お願いします",
      "reading": "おねがいします",
      "romanized": "onegai shimasu",
      "meaning": "Please / request",
      "pos": "expression",
      "pitch_accent": {
        "pattern": "3 (Nakadaka)",
        "mora_contour": ["L", "H", "H", "L", "L", "L", "L", "L"],
        "note": "Sentence ke end mein natural polite cadence rakho."
      },
      "usage_note": "Sabse versatile polite request; shop/cafe mein kabhi awkward nahi lagta."
    }
  ],
  "daily_tip": "Japanese mein 'mora_contour' (L/H) yaad rakhne se speed kam hone par bhi sound natural lagta hai—khaaskar katakana words mein vowels ko cut mat karo."
}
            """.trimIndent()
        ),
        DemoTurn(
            id = "es_marathi",
            label = "Spanish",
            subtitle = "Marathi",
            targetLanguage = "Spanish",
            userPrompt = "मित्राला स्पॅनिशमध्ये कसे भेटायचे ते शिकव.",
            json = """
{
  "schema_version": "2.0",
  "target_language": "Spanish",
  "explanation_language": "Marathi",
  "tutor_reply": {
    "text": "¡Hola! ¿Cómo estás hoy? Qué gusto verte.",
    "phonetic_script": "¡OH-lah! ¿KOH-moh ehs-TAHS oy? Keh GOOS-toh BEHR-teh.",
    "romanized": "Ola! Komo estas oy? Ke gusto berte.",
    "meaning": "हॅलो! आज तू कसा/कशी आहेस? तुला भेटून खूप आनंद झाला.",
    "politeness_level": "casual",
    "politeness_variants": {
      "casual": {
        "text": "¡Hola! ¿Cómo estás hoy? Qué gusto verte.",
        "romanized": "Ola! Komo estas oy? Ke gusto berte.",
        "when_to_use": "मित्र, समवयस्क आणि जवळच्या व्यक्तींसोबत ('tú' रूप)."
      },
      "polite": {
        "text": "Hola, ¿cómo está usted hoy? Mucho gusto verle.",
        "romanized": "Ola, komo esta usted oy? Mucho gusto berle.",
        "when_to_use": "अनोळखी व्यक्ती, वडीलधारी मंडळी आणि ऑफिसमधील सहकाऱ्यांसोबत."
      },
      "formal": {
        "text": "Buenos días, ¿cómo se encuentra usted el día de hoy? Es un placer saludarle.",
        "romanized": "Bwenos diyas, komo se enkwentra usted el diya de oy? Es un plaser saludarle.",
        "when_to_use": "औपचारिक बैठक, मुलाखत किंवा वरिष्ठांसोबत आदरपूर्वक संभाषणात."
      }
    }
  },
  "suggested_replies": [
    {
      "style": "polite",
      "text": "Muy bien, gracias. ¿Y usted?",
      "romanized": "Mui byen, grasyas. I usted?",
      "meaning": "खूप छान आहे, धन्यवाद. आणि आपण?"
    },
    {
      "style": "casual",
      "text": "¡Todo genial! ¿Qué cuentas?",
      "romanized": "Todo khenyal! Ke kwentas?",
      "meaning": "सगळं मस्त आहे! काय चालू आहे?"
    },
    {
      "style": "short",
      "text": "¡Bien, gracias!",
      "romanized": "Byen, grasyas!",
      "meaning": "छान, धन्यवाद!"
    }
  ],
  "word_breakdown": [
    {
      "word": "¡Hola!",
      "reading": "OH-lah",
      "romanized": "ola",
      "meaning": "हॅलो / नमस्कार",
      "pos": "expression",
      "pitch_accent": {
        "pattern": "OH-lah (1st stress)",
        "mora_contour": ["H", "L"],
        "note": "पहिल्या 'O' वर जोर द्या आणि 'H' अजिबात उच्चारू नका."
      },
      "usage_note": "स्पॅनिशमध्ये 'H' नेहमी मूक (silent) असते, त्यामुळे 'होला' नाही तर 'ओला' असे उच्चारतात."
    },
    {
      "word": "¿Cómo",
      "reading": "KOH-moh",
      "romanized": "komo",
      "meaning": "कसे / कसा",
      "pos": "adverb",
      "pitch_accent": {
        "pattern": "KOH-moh (1st stress)",
        "mora_contour": ["H", "L"],
        "note": "तिळक्या रेघेमुळे (ó) पहिल्या अक्षरावर स्पष्ट जोर येतो."
      },
      "usage_note": "प्रश्न विचारताना सुरुवातीला उलटे प्रश्नचिन्ह '¿' वापरतात. मित्रासाठी '¿Cómo estás?' आणि मोठ्यांसाठी '¿Cómo está?' वापरतात."
    },
    {
      "word": "estás",
      "reading": "ehs-TAHS",
      "romanized": "estas",
      "meaning": "तू आहेस (स्थिती/मूडासाठी)",
      "pos": "verb",
      "pitch_accent": {
        "pattern": "ehs-TAHS (2nd stress)",
        "mora_contour": ["L", "H"],
        "note": "दुसऱ्या 'TAHS' वर जोर द्या आणि शेवटचे 's' स्पष्ट बोला."
      },
      "usage_note": "'estar' हे क्रियापद तात्पुरती स्थिती (तब्येत, मूड, ठिकाण) दाखवते. कायमच्या ओळखीसाठी 'ser' वापरतात."
    },
    {
      "word": "hoy?",
      "reading": "oy",
      "romanized": "oy",
      "meaning": "आज",
      "pos": "adverb",
      "pitch_accent": {
        "pattern": "OY (single rising)",
        "mora_contour": ["H"],
        "note": "प्रश्नाच्या शेवटी 'oy' वर स्वर थोडा वर न्यायचा."
      },
      "usage_note": "इथेही सुरुवातीचे 'h' silent आहे; 'hoy' म्हणजे मराठीत 'आज'."
    },
    {
      "word": "Qué gusto",
      "reading": "keh GOOS-toh",
      "romanized": "ke gusto",
      "meaning": "किती आनंद / छान वाटलं",
      "pos": "expression",
      "pitch_accent": {
        "pattern": "keh GOOS-toh",
        "mora_contour": ["L", "H", "L"],
        "note": "'GOOS' वर उबदार जोर देऊन शेवट 'toh' हलका सोडा."
      },
      "usage_note": "खूप नैसर्गिक आणि स्नेहपूर्ण वाक्यप्रचार — 'Nice to' च्या अर्थाने वापरतात."
    },
    {
      "word": "verte.",
      "reading": "BEHR-teh",
      "romanized": "berte",
      "meaning": "तुला पाहून / भेटून",
      "pos": "verb",
      "pitch_accent": {
        "pattern": "BEHR-teh (1st stress)",
        "mora_contour": ["H", "L"],
        "note": "'v' चा मऊ 'b' उच्चार करून पहिल्या 'BEHR' वर जोर द्या."
      },
      "usage_note": "स्पॅनिशमध्ये 'v' चा उच्चार हलक्या 'b' सारखा केला जातो."
    }
  ],
  "daily_tip": "स्पॅनिश उच्चारात दोन सोपे नियम लक्षात ठेवा: 'H' कधीही बोलत नाहीत (Hola = ओला, hoy = ऑय), आणि 'V' बहुतेक वेळा मऊ 'ब' सारखा उच्चारला जातो."
}
            """.trimIndent()
        ),
        DemoTurn(
            id = "ko_english",
            label = "Korean",
            subtitle = "English",
            targetLanguage = "Korean",
            userPrompt = "Teach me a natural Korean greeting for meeting someone new.",
            json = """
{
  "schema_version": "2.0",
  "target_language": "Korean",
  "explanation_language": "English",
  "tutor_reply": {
    "text": "안녕하세요! 처음 뵙겠습니다. 만나서 정말 반가워요.",
    "phonetic_script": "안-녕-하-세-요! 처-음 뵙-겠-습-니-다. 만-나-서 정-말 반-가-워-요.",
    "romanized": "Annyeonghaseyo! Cheoeum boepgetseumnida. Mannaseo jeongmal bangawoyo.",
    "meaning": "Hello! It is my first time meeting you. I am really glad to meet you.",
    "politeness_level": "formal",
    "politeness_variants": {
      "casual": {
        "text": "안녕! 만나서 정말 반가워!",
        "romanized": "Annyeong! Mannaseo jeongmal bangawo!",
        "when_to_use": "Only with close friends your age or younger people (Banmal)."
      },
      "polite": {
        "text": "안녕하세요! 만나서 정말 반가워요.",
        "romanized": "Annyeonghaseyo! Mannaseo jeongmal bangawoyo.",
        "when_to_use": "Everyday warm polite speech (Haeyoche) — safe for most new acquaintances."
      },
      "formal": {
        "text": "안녕하십니까! 처음 뵙겠습니다. 만나서 정말 반갑습니다.",
        "romanized": "Annyeonghasimnikka! Cheoeum boepgetseumnida. Mannaseo jeongmal bangapseumnida.",
        "when_to_use": "Interviews, presentations, elders, or first business introductions (Hasipsioche)."
      }
    }
  },
  "suggested_replies": [
    {
      "style": "polite",
      "text": "저도 만나서 정말 반갑습니다!",
      "romanized": "Jeodo mannaseo jeongmal bangapseumnida!",
      "meaning": "I am also very pleased to meet you!"
    },
    {
      "style": "casual",
      "text": "안녕! 반가워!",
      "romanized": "Annyeong! Bangawo!",
      "meaning": "Hi! Nice to meet you!"
    },
    {
      "style": "short",
      "text": "반가워요!",
      "romanized": "Bangawoyo!",
      "meaning": "Nice to meet you!"
    }
  ],
  "word_breakdown": [
    {
      "word": "안녕하세요",
      "reading": "안-녕-하-세-요",
      "romanized": "annyeonghaseyo",
      "meaning": "Hello (polite)",
      "pos": "expression",
      "pitch_accent": {
        "pattern": "LHHLH",
        "mora_contour": ["L", "H", "H", "L", "H"],
        "note": "Start softly low on 'an', flow smoothly, and end with a gentle rise on 'yo'."
      },
      "usage_note": "Safe, polite greeting for almost anyone you meet in Korea. Add a slight bow when saying it."
    },
    {
      "word": "처음",
      "reading": "처-음",
      "romanized": "cheoeum",
      "meaning": "first time",
      "pos": "noun",
      "pitch_accent": {
        "pattern": "LH",
        "mora_contour": ["L", "H"],
        "note": "Keep 'cheo' relaxed and let 'eum' sit slightly clearer."
      },
      "usage_note": "Frequently paired with meeting verbs for respectful first introductions."
    },
    {
      "word": "뵙겠습니다",
      "reading": "뵙-겠-습-니-다",
      "romanized": "boepgetseumnida",
      "meaning": "humble form of 'meeting you'",
      "pos": "verb",
      "pitch_accent": {
        "pattern": "LHLLL",
        "mora_contour": ["L", "H", "L", "L", "L"],
        "note": "Drop smoothly on '-seumnida' for a calm, respectful tone."
      },
      "usage_note": "A respectful business or formal phrase. Don't use this with close friends of your age — use 'bangawoyo' instead."
    },
    {
      "word": "만나서",
      "reading": "만-나-서",
      "romanized": "mannaseo",
      "meaning": "because we met / meeting you",
      "pos": "verb",
      "pitch_accent": {
        "pattern": "LHH",
        "mora_contour": ["L", "H", "H"],
        "note": "Pronounce the double 'n' cleanly without pausing."
      },
      "usage_note": "From 'mannada' (to meet) + '-seo' (connector meaning 'so / because')."
    },
    {
      "word": "정말",
      "reading": "정-말",
      "romanized": "jeongmal",
      "meaning": "really / truly",
      "pos": "adverb",
      "pitch_accent": {
        "pattern": "HL",
        "mora_contour": ["H", "L"],
        "note": "Give light emphasis to 'jeong' to sound genuinely glad."
      },
      "usage_note": "More natural and polite than 'jinjja' (which is slightly more casual/emphatic)."
    },
    {
      "word": "반가워요",
      "reading": "반-가-워-요",
      "romanized": "bangawoyo",
      "meaning": "glad / happy to meet",
      "pos": "adjective",
      "pitch_accent": {
        "pattern": "LHHL",
        "mora_contour": ["L", "H", "H", "L"],
        "note": "Keep a friendly smile in your voice as '-woyo' tapers down."
      },
      "usage_note": "Standard polite form ending in '-yo'. Drop '-yo' ('bangawo') only with close friends or younger learners."
    }
  ],
  "daily_tip": "Notice the polite endings: '-seumnida' sounds formal (interviews, elders), '-yo' is warm everyday polite (most situations), and dropping '-yo' is casual (friends your age)."
}
            """.trimIndent()
        )
    )
}
