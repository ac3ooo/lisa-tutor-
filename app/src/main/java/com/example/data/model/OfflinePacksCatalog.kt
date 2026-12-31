package com.example.data.model

object OfflinePacksCatalog {
    val packs: List<OfflinePack> = listOf(
        OfflinePack(
            id = "pack_cafe_order",
            title = "Cafe Order",
            scenarioTag = "Food & Drink",
            targetLanguage = "Japanese",
            explanationLanguage = "Hinglish",
            userPrompt = "Tokyo cafe mein coffee aur pastry order karni hai",
            json = """
{
  "schema_version": "2.0",
  "target_language": "Japanese",
  "explanation_language": "Hinglish",
  "tutor_reply": {
    "text": "お待たせしました！ホットラテを一つと、チーズケーキをお願いします。",
    "phonetic_script": "おまたせしました！ ほっとらて を ひとつ と、 ちーずけーき を おねがいします。",
    "romanized": "Omatase shimashita! Hotto rate o hitotsu to, chiizukeeki o onegaishimasu.",
    "meaning": "Intezaar karwane ke liye maafi! Ek hot latte aur ek cheesecake dijiye.",
    "politeness_level": "polite",
    "politeness_variants": {
      "casual": {
        "text": "ごめん、ホットラテ一つとチーズケーキちょうだい！",
        "romanized": "Gomen, hotto rate hitotsu to chiizukeeki choudai!",
        "when_to_use": "Sirf dost ya familiar barista ke saath relaxed setting mein."
      },
      "polite": {
        "text": "ホットラテを一つと、チーズケーキをお願いします。",
        "romanized": "Hotto rate o hitotsu to, chiizukeeki o onegaishimasu.",
        "when_to_use": "Kisi bhi normal cafe ya restaurant mein sabse natural polite order."
      },
      "formal": {
        "text": "お待たせいたしました。ホットラテを一つと、チーズケーキをお願いいたします。",
        "romanized": "Omatase itashimashita. Hotto rate o hitotsu to, chiizukeeki o onegai itashimasu.",
        "when_to_use": "5-star hotel lounge, formal hosting, ya senior clients ke saamne."
      }
    }
  },
  "suggested_replies": [
    {
      "style": "polite",
      "text": "店内でお召し上がりですか？",
      "romanized": "Tennai de omeshiagari desu ka?",
      "meaning": "Kya aap yahin baithenge?"
    },
    {
      "style": "casual",
      "text": "持ち帰りでいいよ。",
      "romanized": "Mochikaeri de ii yo.",
      "meaning": "Takeaway chalega."
    },
    {
      "style": "short",
      "text": "ここで飲みます！",
      "romanized": "Koko de nomimasu!",
      "meaning": "Yahin piyunga!"
    }
  ],
  "word_breakdown": [
    {
      "word": "ラテ",
      "reading": "らて",
      "romanized": "rate",
      "meaning": "latte coffee",
      "pos": "noun",
      "pitch_accent": {
        "pattern": "HL (Atamadaka)",
        "mora_contour": ["H", "L"],
        "note": "Pehle mora 'ra' par high pitch aur 'te' par sharp drop."
      },
      "usage_note": "English loanword Katakana mein. Pitch accent pehle mora par high hai."
    },
    {
      "word": "一つ",
      "reading": "ひとつ",
      "romanized": "hitotsu",
      "meaning": "ek item",
      "pos": "counter",
      "pitch_accent": {
        "pattern": "LHL (Nakadaka)",
        "mora_contour": ["L", "H", "L"],
        "note": "'to' high bolo; 'hi' aur 'tsu' dono softly low rahenge."
      },
      "usage_note": "Cafe/restaurant mein count karne ke liye sabse natural counter."
    },
    {
      "word": "箸 / 橋",
      "reading": "はし",
      "romanized": "hashi",
      "meaning": "chopsticks (HL) vs bridge (LH)",
      "pos": "noun",
      "pitch_accent": {
        "pattern": "HL vs LH",
        "mora_contour": ["H", "L"],
        "note": "箸 (chopsticks) = HA-shi (HL). 橋 (bridge) = ha-SHI (LH)!"
      },
      "usage_note": "Classic pitch contrast! Chopsticks = HL (HA-shi, pehla high), Bridge = LH (ha-SHI, doosra high)."
    },
    {
      "word": "お願いします",
      "reading": "おねがいします",
      "romanized": "onegaishimasu",
      "meaning": "please / kripya",
      "pos": "expression",
      "pitch_accent": {
        "pattern": "LHHHLHL",
        "mora_contour": ["L", "H", "H", "H", "L", "H", "L"],
        "note": "Start soft 'o' low, climb to 'negai', end with subtle drop on 'su'."
      },
      "usage_note": "Order karte waqt 'kudasai' se zyada respectful aur warm tone."
    }
  ],
  "daily_tip": "Pitch accent tip: 箸 (hashi = HL, chopsticks) mein 'ha' high hota hai, jabki 橋 (hashi = LH, bridge) mein 'shi' high hota hai. Slow 0.75x TTS sun kar repeat karo!"
}
            """.trimIndent()
        ),
        OfflinePack(
            id = "pack_railway_station",
            title = "Railway Station",
            scenarioTag = "Travel",
            targetLanguage = "Japanese",
            explanationLanguage = "Hinglish",
            userPrompt = "Station par Tokyo jaane wali train ka platform kaise puchhein?",
            json = """
{
  "schema_version": "2.0",
  "target_language": "Japanese",
  "explanation_language": "Hinglish",
  "tutor_reply": {
    "text": "すみません、東京行きの電車は何番線ですか？",
    "phonetic_script": "すみません、 とうきょうゆき の でんしゃ は なんばんせん です か？",
    "romanized": "Sumimasen, Toukyou-yuki no densha wa nanbansen desu ka?",
    "meaning": "Excuse me, Tokyo jaane wali train kis platform number par hai?",
    "politeness_level": "polite",
    "politeness_variants": {
      "casual": {
        "text": "ねえ、東京行きの電車ってどのホーム？",
        "romanized": "Nee, Toukyou-yuki no densha tte dono hoomu?",
        "when_to_use": "Saath travel kar rahe friends se platform puchhne ke liye."
      },
      "polite": {
        "text": "すみません、東京行きの電車は何番線ですか？",
        "romanized": "Sumimasen, Toukyou-yuki no densha wa nanbansen desu ka?",
        "when_to_use": "Station staff ya strangers se rasta puchhne ka best standard phrase."
      },
      "formal": {
        "text": "恐れ入りますが、東京行きの電車は何番線から発車いたしますか？",
        "romanized": "Osoreirimasu ga, Toukyou-yuki no densha wa nanbansen kara hassha itashimasu ka?",
        "when_to_use": "Shinkansen concierge desk ya formal inquiry counter par."
      }
    }
  },
  "suggested_replies": [
    {
      "style": "polite",
      "text": "三番線から出発しますよ。",
      "romanized": "Sanbansen kara shuppatsu shimasu yo.",
      "meaning": "Platform number 3 se nikalti hai."
    },
    {
      "style": "casual",
      "text": "あっちの3番ホームだよ。",
      "romanized": "Acchi no sanban hoomu da yo.",
      "meaning": "Udhar platform 3 hai."
    },
    {
      "style": "short",
      "text": "3番線です！",
      "romanized": "Sanbansen desu!",
      "meaning": "Platform 3 hai!"
    }
  ],
  "word_breakdown": [
    {
      "word": "すみません",
      "reading": "すみません",
      "romanized": "sumimasen",
      "meaning": "excuse me / sorry",
      "pos": "expression",
      "pitch_accent": {
        "pattern": "LHHHL",
        "mora_contour": ["L", "H", "H", "H", "L"],
        "note": "'su' soft low se shuru karke 'masen' smoothly down drop karo."
      },
      "usage_note": "Rasta puchhne ya attention lene ke liye best polite opener."
    },
    {
      "word": "東京",
      "reading": "とうきょう",
      "romanized": "toukyou",
      "meaning": "Tokyo",
      "pos": "noun",
      "pitch_accent": {
        "pattern": "LHHH (Heiban)",
        "mora_contour": ["L", "H", "H", "H"],
        "note": "Heiban (flat): 'to' low, baaki poora steadily high bina drop ke."
      },
      "usage_note": "Flat pitch (heiban) — 'to' low, baaki sab steadily high."
    },
    {
      "word": "電車",
      "reading": "でんしゃ",
      "romanized": "densha",
      "meaning": "train",
      "pos": "noun",
      "pitch_accent": {
        "pattern": "LHH (Heiban)",
        "mora_contour": ["L", "H", "H"],
        "note": "'de' low rakho aur 'nsha' ko upar steady hold karo."
      },
      "usage_note": "Normal city trains ke liye 'densha' aur bullet train ke liye 'shinkansen'."
    },
    {
      "word": "何番線",
      "reading": "なんばんせん",
      "romanized": "nanbansen",
      "meaning": "which platform number",
      "pos": "noun",
      "pitch_accent": {
        "pattern": "LHHLLL",
        "mora_contour": ["L", "H", "H", "L", "L", "L"],
        "note": "'nanban' upar bolo aur 'sen' ke taraf pitch smoothly niche laao."
      },
      "usage_note": "'nan' (which) + 'ban' (number) + 'sen' (track/line)."
    }
  ],
  "daily_tip": "Station announcements mein 'mamonaku' (jald hi) aur 'hassha' (departure) zaroor suno — platform number ke turant baad yeh bolte hain!"
}
            """.trimIndent()
        ),
        OfflinePack(
            id = "pack_self_intro",
            title = "Self Intro",
            scenarioTag = "Introductions",
            targetLanguage = "Korean",
            explanationLanguage = "English",
            userPrompt = "Help me introduce myself politely in Korean from India",
            json = """
{
  "schema_version": "2.0",
  "target_language": "Korean",
  "explanation_language": "English",
  "tutor_reply": {
    "text": "안녕하세요! 저는 인도에서 온 개발자입니다. 만나서 반갑습니다!",
    "phonetic_script": "안-녕-하-세-요! 저-는 인-도-에-서 온 개-발-자-입-니-다. 만-나-서 반-갑-습-니-다!",
    "romanized": "Annyeonghaseyo! Jeoneun Indoeseo on gaebaljaimnida. Mannaseo bangapseumnida!",
    "meaning": "Hello! I am a developer from India. Very nice to meet you!",
    "politeness_level": "formal",
    "politeness_variants": {
      "casual": {
        "text": "안녕! 난 인도에서 온 개발자야. 반가워!",
        "romanized": "Annyeong! Nan Indoeseo on gaebaljaya. Bangawo!",
        "when_to_use": "Only with friends of the same age or younger in casual hangouts."
      },
      "polite": {
        "text": "안녕하세요! 저는 인도에서 온 개발자예요. 반가워요!",
        "romanized": "Annyeonghaseyo! Jeoneun Indoeseo on gaebaljayeyo. Bangawoyo!",
        "when_to_use": "Best everyday choice for coworkers, language partners, and new friends."
      },
      "formal": {
        "text": "안녕하십니까! 저는 인도에서 온 개발자입니다. 잘 부탁드립니다.",
        "romanized": "Annyeonghasimnikka! Jeoneun Indoeseo on gaebaljaimnida. Jal butakdeurimnida.",
        "when_to_use": "Job interviews, formal meetings, or speaking to elders and executives."
      }
    }
  },
  "suggested_replies": [
    {
      "style": "polite",
      "text": "어느 도시에서 오셨어요?",
      "romanized": "Eoneu dosieseo osyeosseoyo?",
      "meaning": "Which city are you from?"
    },
    {
      "style": "casual",
      "text": "와, 멋지다! 한국어 잘하네!",
      "romanized": "Wa, meotjida! Hangugeo jalhane!",
      "meaning": "Wow, cool! Your Korean is good!"
    },
    {
      "style": "short",
      "text": "반갑습니다!",
      "romanized": "Bangapseumnida!",
      "meaning": "Nice to meet you!"
    }
  ],
  "word_breakdown": [
    {
      "word": "저는",
      "reading": "저-는",
      "romanized": "jeoneun",
      "meaning": "I (humble/polite)",
      "pos": "pronoun",
      "pitch_accent": {
        "pattern": "LH",
        "mora_contour": ["L", "H"],
        "note": "Start softly low on 'jeo' and keep 'neun' neutral-high."
      },
      "usage_note": "Always use 'jeoneun' with strangers or elders; use 'na/nan' only with close friends."
    },
    {
      "word": "인도에서",
      "reading": "인-도-에-서",
      "romanized": "indoeseo",
      "meaning": "from India",
      "pos": "noun",
      "pitch_accent": {
        "pattern": "LHHH",
        "mora_contour": ["L", "H", "H", "H"],
        "note": "Keep syllable rhythm even — Korean uses smooth phrasing rather than sharp stress."
      },
      "usage_note": "Country name + '-eseo' expresses origin ('from')."
    },
    {
      "word": "개발자",
      "reading": "개-발-자",
      "romanized": "gaebalja",
      "meaning": "developer",
      "pos": "noun",
      "pitch_accent": {
        "pattern": "LHL",
        "mora_contour": ["L", "H", "L"],
        "note": "Keep 'bal' crisp before lightly lowering on 'ja'."
      },
      "usage_note": "Swap with 'haksaeng' (student) or 'dijaineo' (designer) to personalize your intro."
    },
    {
      "word": "반갑습니다",
      "reading": "반-갑-습-니-다",
      "romanized": "bangapseumnida",
      "meaning": "pleased to meet you",
      "pos": "expression",
      "pitch_accent": {
        "pattern": "LHLLL",
        "mora_contour": ["L", "H", "L", "L", "L"],
        "note": "Pronounce 'ㅂ' before 'ㄴ' as a soft 'm' sound ('seumnida', not 'seubnida')."
      },
      "usage_note": "Classic polite-formal closing for first introductions."
    }
  ],
  "daily_tip": "Use the Politeness tabs above! Korean switches smoothly between 'nan / -ya' (friends), 'jeoneun / -yeyo' (everyday polite), and 'jeoneun / -imnida' (formal)."
}
            """.trimIndent()
        ),
        OfflinePack(
            id = "pack_casual_chat",
            title = "Casual Chat",
            scenarioTag = "Everyday",
            targetLanguage = "Spanish",
            explanationLanguage = "Marathi",
            userPrompt = "मित्रासोबत वीकेंडबद्दल गप्पा मारण्यासाठी स्पॅनिश वाक्ये शिकव.",
            json = """
{
  "schema_version": "2.0",
  "target_language": "Spanish",
  "explanation_language": "Marathi",
  "tutor_reply": {
    "text": "¿Qué planes tienes para este fin de semana?",
    "phonetic_script": "¿keh PLAH-nehs TYEH-nehs PAH-rah EHS-teh feen deh seh-MAH-nah?",
    "romanized": "Ke planes tyenes para este fin de semana?",
    "meaning": "या वीकेंडला तुझे काय प्लॅन्स आहेत?",
    "politeness_level": "casual",
    "politeness_variants": {
      "casual": {
        "text": "¿Qué planes tienes para este fin de semana?",
        "romanized": "Ke planes tyenes para este fin de semana?",
        "when_to_use": "मित्र किंवा जवळच्या व्यक्तीसोबत गप्पा मारताना ('tú' रूप)."
      },
      "polite": {
        "text": "¿Tiene algún plan para este fin de semana?",
        "romanized": "Tyene algun plan para este fin de semana?",
        "when_to_use": "नवीन ओळखीच्या व्यक्ती किंवा सहकाऱ्यांशी आदराने बोलताना ('usted')."
      },
      "formal": {
        "text": "Disculpe, ¿podría contarme sus planes para este fin de semana?",
        "romanized": "Diskulpe, podriya kontarme sus planes para este fin de semana?",
        "when_to_use": "वरिष्ठ किंवा औपचारिक कार्यक्रमात अतिशय नम्रपणे विचारताना."
      }
    }
  },
  "suggested_replies": [
    {
      "style": "polite",
      "text": "Voy a descansar en casa con mi familia.",
      "romanized": "Boy a deskansar en kasa kon mi familya.",
      "meaning": "मी कुटुंबासोबत घरी आराम करणार आहे."
    },
    {
      "style": "casual",
      "text": "¡Vamos a tomar un café el sábado!",
      "romanized": "Bamos a tomar un kafe el sabado!",
      "meaning": "शनिवारी कॉफी प्यायला जाऊया!"
    },
    {
      "style": "short",
      "text": "¡Nada especial!",
      "romanized": "Nada espesyal!",
      "meaning": "काही खास नाही!"
    }
  ],
  "word_breakdown": [
    {
      "word": "planes",
      "reading": "PLAH-nehs",
      "romanized": "planes",
      "meaning": "प्लॅन्स / योजना",
      "pos": "noun",
      "pitch_accent": {
        "pattern": "PLAH-nehs (1st stress)",
        "mora_contour": ["H", "L"],
        "note": "पहिल्या 'PLAH' अक्षरावर जोर द्या."
      },
      "usage_note": "मराठीप्रमाणेच बहुवचनी रूप — जोर पहिल्या अक्षरावर (PLAH)."
    },
    {
      "word": "tienes",
      "reading": "TYEH-nehs",
      "romanized": "tyenes",
      "meaning": "तुझ्याकडे आहे (casual)",
      "pos": "verb",
      "pitch_accent": {
        "pattern": "TYEH-nehs (1st stress)",
        "mora_contour": ["H", "L"],
        "note": "'TYEH' उच्चार स्पष्ट ठेवून 'nehs' सौम्य बोला."
      },
      "usage_note": "'tú' (तू) साठी 'tienes' आणि 'usted' (आपण) साठी 'tiene' वापरतात."
    },
    {
      "word": "semana",
      "reading": "seh-MAH-nah",
      "romanized": "semana",
      "meaning": "आठवडा",
      "pos": "noun",
      "pitch_accent": {
        "pattern": "seh-MAH-nah (2nd stress)",
        "mora_contour": ["L", "H", "L"],
        "note": "मधल्या 'MAH' वर योग्य जोर दिल्यास स्पॅनिश उच्चार नैसर्गिक वाटतो."
      },
      "usage_note": "'fin de semana' म्हणजे मराठीत 'आठवड्याचा शेवट / वीकेंड'."
    }
  ],
  "daily_tip": "स्पॅनिशमध्ये शब्दावर योग्य stress (उच्चार-जोर) दिल्यास वाक्य नैसर्गिक वाटते — उदाहरणार्थ 'se-MA-na' मध्ये मधल्या 'MA' वर जोर द्या!"
}
            """.trimIndent()
        )
    )
}
