package com.example.islamic

/** One thing said in prayer: Arabic, how to pronounce it in Bangla and English, and what it means. */
data class Recitation(
    val id: String,
    val nameEn: String,
    val nameBn: String,
    val arabic: String,
    val banglaPronunciation: String,
    val englishPronunciation: String,
    val meaningBn: String,
    val meaningEn: String,
    val timesEn: String = "",
    val timesBn: String = ""
)

/** One step of "how to pray", with what to do and what to say. */
data class PrayerStep(
    val number: Int,
    val titleEn: String,
    val titleBn: String,
    val doEn: String,
    val doBn: String,
    val recitationIds: List<String> = emptyList()
)

data class WuduStep(val textEn: String, val textBn: String, val fard: Boolean = false)

/** Rakats of one prayer in the Hanafi order used in Bangladesh. */
data class RakatRow(
    val nameEn: String,
    val nameBn: String,
    val sunnahBefore: Int,
    val sunnahBeforeOptional: Boolean,
    val fard: Int,
    val sunnahAfter: Int,
    val witr: Int,
    val nafl: Int,
    val noteEn: String = "",
    val noteBn: String = ""
) {
    val total: Int get() = sunnahBefore + fard + sunnahAfter + witr + nafl
}

data class MistakeTip(val wrongEn: String, val wrongBn: String, val rightEn: String, val rightBn: String)

object NamazGuideContent {

    val recitations: List<Recitation> = listOf(
        Recitation(
            id = "rec_takbir",
            nameEn = "Takbir", nameBn = "তাকবীর",
            arabic = "اللَّهُ أَكْبَرُ",
            banglaPronunciation = "আল্লাহু আকবার",
            englishPronunciation = "Allahu Akbar",
            meaningBn = "আল্লাহ সবচেয়ে মহান।",
            meaningEn = "Allah is the Greatest."
        ),
        Recitation(
            id = "rec_thana",
            nameEn = "Thana (opening)", nameBn = "সানা",
            arabic = "سُبْحَانَكَ اللَّهُمَّ وَبِحَمْدِكَ، وَتَبَارَكَ اسْمُكَ، وَتَعَالَى جَدُّكَ، وَلَا إِلَهَ غَيْرُكَ",
            banglaPronunciation = "সুবহানাকা আল্লাহুম্মা ওয়া বিহামদিকা, ওয়া তাবারাকাসমুকা, ওয়া তাআলা জাদ্দুকা, ওয়া লা ইলাহা গাইরুক।",
            englishPronunciation = "Subhanakallahumma wa bihamdika, wa tabarakasmuka, wa ta'ala jadduka, wa la ilaha ghairuk.",
            meaningBn = "হে আল্লাহ! আপনি পবিত্র, সকল প্রশংসা আপনার। আপনার নাম বরকতময়, আপনার মর্যাদা সুউচ্চ, আপনি ছাড়া কোনো ইলাহ নেই।",
            meaningEn = "Glory be to You, O Allah, and all praise. Blessed is Your name, high is Your majesty, and there is no god but You."
        ),
        Recitation(
            id = "rec_taawwudh",
            nameEn = "Ta'awwudh", nameBn = "আউযুবিল্লাহ",
            arabic = "أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ الرَّجِيمِ",
            banglaPronunciation = "আউযু বিল্লাহি মিনাশ শাইতানির রাজীম।",
            englishPronunciation = "A'udhu billahi minash-shaitanir-rajim.",
            meaningBn = "আমি বিতাড়িত শয়তান থেকে আল্লাহর কাছে আশ্রয় চাই।",
            meaningEn = "I seek refuge in Allah from Satan, the outcast."
        ),
        Recitation(
            id = "rec_bismillah",
            nameEn = "Bismillah", nameBn = "বিসমিল্লাহ",
            arabic = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
            banglaPronunciation = "বিসমিল্লাহির রাহমানির রাহীম।",
            englishPronunciation = "Bismillahir-Rahmanir-Rahim.",
            meaningBn = "পরম করুণাময়, অতি দয়ালু আল্লাহর নামে।",
            meaningEn = "In the name of Allah, the Most Gracious, the Most Merciful."
        ),
        Recitation(
            id = "rec_fatiha",
            nameEn = "Surah Al-Fatiha", nameBn = "সূরা ফাতিহা",
            arabic = "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ ۝ الرَّحْمَٰنِ الرَّحِيمِ ۝ مَالِكِ يَوْمِ الدِّينِ ۝ إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ ۝ اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ ۝ صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ",
            banglaPronunciation = "আলহামদু লিল্লাহি রব্বিল আলামীন। আর রাহমানির রাহীম। মালিকি ইয়াওমিদ্দীন। ইয়্যাকা না'বুদু ওয়া ইয়্যাকা নাসতাঈন। ইহদিনাস সিরাতাল মুসতাকীম। সিরাতাল্লাযীনা আন'আমতা আলাইহিম, গাইরিল মাগদূবি আলাইহিম ওয়ালাদ দোয়াল্লীন। (আমীন)",
            englishPronunciation = "Alhamdu lillahi Rabbil-'alamin. Ar-Rahmanir-Rahim. Maliki yawmid-din. Iyyaka na'budu wa iyyaka nasta'in. Ihdinas-siratal-mustaqim. Siratal-ladhina an'amta 'alaihim, ghairil-maghdubi 'alaihim wa lad-dallin. (Amin)",
            meaningBn = "সকল প্রশংসা জগতসমূহের প্রতিপালক আল্লাহর জন্য। যিনি পরম করুণাময়, অতি দয়ালু। বিচার দিনের মালিক। আমরা কেবল আপনারই ইবাদত করি এবং কেবল আপনারই সাহায্য চাই। আমাদের সরল পথ দেখান, তাদের পথ যাদের আপনি অনুগ্রহ করেছেন, যারা গজবপ্রাপ্ত নয় এবং পথভ্রষ্টও নয়।",
            meaningEn = "All praise is for Allah, Lord of the worlds, the Most Gracious, the Most Merciful, Master of the Day of Judgement. You alone we worship and You alone we ask for help. Guide us on the straight path, the path of those You have blessed, not of those who earned Your anger, nor of those who went astray."
        ),
        Recitation(
            id = "rec_ruku",
            nameEn = "In Ruku", nameBn = "রুকুর তাসবীহ",
            arabic = "سُبْحَانَ رَبِّيَ الْعَظِيمِ",
            banglaPronunciation = "সুবহানা রব্বিয়াল আযীম।",
            englishPronunciation = "Subhana Rabbiyal-'Azim.",
            meaningBn = "আমার মহান প্রতিপালকের পবিত্রতা ঘোষণা করছি।",
            meaningEn = "Glory be to my Lord, the Most Great.",
            timesEn = "3 times", timesBn = "৩ বার"
        ),
        Recitation(
            id = "rec_tasmi",
            nameEn = "Rising from Ruku", nameBn = "রুকু থেকে ওঠার সময়",
            arabic = "سَمِعَ اللَّهُ لِمَنْ حَمِدَهُ",
            banglaPronunciation = "সামিআল্লাহু লিমান হামিদাহ।",
            englishPronunciation = "Sami'Allahu liman hamidah.",
            meaningBn = "যে আল্লাহর প্রশংসা করে, আল্লাহ তা শোনেন।",
            meaningEn = "Allah hears the one who praises Him."
        ),
        Recitation(
            id = "rec_tahmid",
            nameEn = "Standing straight", nameBn = "সোজা দাঁড়িয়ে",
            arabic = "رَبَّنَا وَلَكَ الْحَمْدُ",
            banglaPronunciation = "রব্বানা ওয়া লাকাল হামদ।",
            englishPronunciation = "Rabbana wa lakal-hamd.",
            meaningBn = "হে আমাদের প্রতিপালক, সকল প্রশংসা আপনারই।",
            meaningEn = "Our Lord, all praise is Yours."
        ),
        Recitation(
            id = "rec_sujood",
            nameEn = "In Sujood", nameBn = "সিজদার তাসবীহ",
            arabic = "سُبْحَانَ رَبِّيَ الْأَعْلَى",
            banglaPronunciation = "সুবহানা রব্বিয়াল আ'লা।",
            englishPronunciation = "Subhana Rabbiyal-A'la.",
            meaningBn = "আমার সর্বোচ্চ প্রতিপালকের পবিত্রতা ঘোষণা করছি।",
            meaningEn = "Glory be to my Lord, the Most High.",
            timesEn = "3 times", timesBn = "৩ বার"
        ),
        Recitation(
            id = "rec_jalsa",
            nameEn = "Between the two sujoods", nameBn = "দুই সিজদার মাঝে",
            arabic = "رَبِّ اغْفِرْ لِي",
            banglaPronunciation = "রব্বিগফির লী।",
            englishPronunciation = "Rabbighfir li.",
            meaningBn = "হে আমার প্রতিপালক, আমাকে ক্ষমা করুন।",
            meaningEn = "My Lord, forgive me."
        ),
        Recitation(
            id = "rec_tashahhud",
            nameEn = "Tashahhud (Attahiyyatu)", nameBn = "তাশাহহুদ (আত্তাহিয়্যাতু)",
            arabic = "التَّحِيَّاتُ لِلَّهِ وَالصَّلَوَاتُ وَالطَّيِّبَاتُ، السَّلَامُ عَلَيْكَ أَيُّهَا النَّبِيُّ وَرَحْمَةُ اللَّهِ وَبَرَكَاتُهُ، السَّلَامُ عَلَيْنَا وَعَلَى عِبَادِ اللَّهِ الصَّالِحِينَ، أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ وَأَشْهَدُ أَنَّ مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ",
            banglaPronunciation = "আত্তাহিয়্যাতু লিল্লাহি ওয়াস সালাওয়াতু ওয়াত তাইয়্যিবাতু, আসসালামু আলাইকা আইয়্যুহান নাবিয়্যু ওয়া রাহমাতুল্লাহি ওয়া বারাকাতুহু, আসসালামু আলাইনা ওয়া আলা ইবাদিল্লাহিস সালিহীন, আশহাদু আল্লা ইলাহা ইল্লাল্লাহু ওয়া আশহাদু আন্না মুহাম্মাদান আবদুহু ওয়া রাসূলুহু।",
            englishPronunciation = "At-tahiyyatu lillahi was-salawatu wat-tayyibatu, as-salamu 'alaika ayyuhan-nabiyyu wa rahmatullahi wa barakatuh, as-salamu 'alaina wa 'ala 'ibadillahis-salihin, ashhadu alla ilaha illallahu wa ashhadu anna Muhammadan 'abduhu wa rasuluh.",
            meaningBn = "সকল সম্মান, ইবাদত ও পবিত্রতা আল্লাহর জন্য। হে নবী, আপনার প্রতি শান্তি, আল্লাহর রহমত ও বরকত বর্ষিত হোক। আমাদের প্রতি এবং আল্লাহর নেক বান্দাদের প্রতি শান্তি বর্ষিত হোক। আমি সাক্ষ্য দিচ্ছি যে আল্লাহ ছাড়া কোনো ইলাহ নেই এবং মুহাম্মাদ তাঁর বান্দা ও রাসূল।",
            meaningEn = "All greetings, prayers and good things are for Allah. Peace be upon you, O Prophet, and the mercy of Allah and His blessings. Peace be upon us and upon the righteous servants of Allah. I bear witness that there is no god but Allah, and I bear witness that Muhammad is His servant and Messenger."
        ),
        Recitation(
            id = "rec_durood",
            nameEn = "Durood Ibrahim", nameBn = "দরূদে ইবরাহীম",
            arabic = "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ، كَمَا صَلَّيْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ، إِنَّكَ حَمِيدٌ مَجِيدٌ، اللَّهُمَّ بَارِكْ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ، كَمَا بَارَكْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ، إِنَّكَ حَمِيدٌ مَجِيدٌ",
            banglaPronunciation = "আল্লাহুম্মা সাল্লি আলা মুহাম্মাদিও ওয়া আলা আলি মুহাম্মাদিন, কামা সাল্লাইতা আলা ইবরাহীমা ওয়া আলা আলি ইবরাহীমা, ইন্নাকা হামীদুম মাজীদ। আল্লাহুম্মা বারিক আলা মুহাম্মাদিও ওয়া আলা আলি মুহাম্মাদিন, কামা বারাকতা আলা ইবরাহীমা ওয়া আলা আলি ইবরাহীমা, ইন্নাকা হামীদুম মাজীদ।",
            englishPronunciation = "Allahumma salli 'ala Muhammadin wa 'ala ali Muhammad, kama sallaita 'ala Ibrahima wa 'ala ali Ibrahim, innaka Hamidum Majid. Allahumma barik 'ala Muhammadin wa 'ala ali Muhammad, kama barakta 'ala Ibrahima wa 'ala ali Ibrahim, innaka Hamidum Majid.",
            meaningBn = "হে আল্লাহ! মুহাম্মাদ ও তাঁর পরিবারের উপর রহমত বর্ষণ করুন, যেমন আপনি ইবরাহীম ও তাঁর পরিবারের উপর রহমত বর্ষণ করেছেন। নিশ্চয়ই আপনি প্রশংসিত ও মহিমান্বিত। হে আল্লাহ! মুহাম্মাদ ও তাঁর পরিবারের উপর বরকত দিন, যেমন আপনি ইবরাহীম ও তাঁর পরিবারের উপর বরকত দিয়েছেন। নিশ্চয়ই আপনি প্রশংসিত ও মহিমান্বিত।",
            meaningEn = "O Allah, send prayers upon Muhammad and the family of Muhammad, as You sent prayers upon Ibrahim and the family of Ibrahim; You are Praiseworthy, Glorious. O Allah, bless Muhammad and the family of Muhammad, as You blessed Ibrahim and the family of Ibrahim; You are Praiseworthy, Glorious."
        ),
        Recitation(
            id = "rec_masura",
            nameEn = "Dua Masura", nameBn = "দোয়া মাসূরা",
            arabic = "اللَّهُمَّ إِنِّي ظَلَمْتُ نَفْسِي ظُلْمًا كَثِيرًا، وَلَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ، فَاغْفِرْ لِي مَغْفِرَةً مِنْ عِنْدِكَ، وَارْحَمْنِي، إِنَّكَ أَنْتَ الْغَفُورُ الرَّحِيمُ",
            banglaPronunciation = "আল্লাহুম্মা ইন্নী যলামতু নাফসী যুলমান কাসীরাও, ওয়ালা ইয়াগফিরুয যুনূবা ইল্লা আনতা, ফাগফিরলী মাগফিরাতাম মিন ইনদিকা, ওয়ারহামনী, ইন্নাকা আনতাল গাফূরুর রাহীম।",
            englishPronunciation = "Allahumma inni zalamtu nafsi zulman kathira, wa la yaghfirudh-dhunuba illa anta, faghfir li maghfiratam min 'indika, warhamni, innaka antal-Ghafurur-Rahim.",
            meaningBn = "হে আল্লাহ! আমি নিজের উপর অনেক জুলুম করেছি, আর আপনি ছাড়া কেউ গুনাহ ক্ষমা করতে পারে না। তাই আপনার পক্ষ থেকে আমাকে ক্ষমা করুন এবং আমার প্রতি দয়া করুন। নিশ্চয়ই আপনি ক্ষমাশীল, পরম দয়ালু।",
            meaningEn = "O Allah, I have wronged myself greatly, and none forgives sins but You. So forgive me with forgiveness from You and have mercy on me. You are the Forgiving, the Merciful."
        ),
        Recitation(
            id = "rec_salam",
            nameEn = "Salam (ending)", nameBn = "সালাম",
            arabic = "السَّلَامُ عَلَيْكُمْ وَرَحْمَةُ اللَّهِ",
            banglaPronunciation = "আসসালামু আলাইকুম ওয়া রাহমাতুল্লাহ।",
            englishPronunciation = "As-salamu 'alaikum wa rahmatullah.",
            meaningBn = "আপনাদের উপর শান্তি ও আল্লাহর রহমত বর্ষিত হোক।",
            meaningEn = "Peace be upon you and the mercy of Allah.",
            timesEn = "right, then left", timesBn = "ডানে, তারপর বামে"
        )
    )

    fun recitation(id: String): Recitation? = recitations.firstOrNull { it.id == id }

    val prayerSteps: List<PrayerStep> = listOf(
        PrayerStep(
            1, "Intention and Takbir", "নিয়ত ও তাকবীরে তাহরীমা",
            "Face the Qiblah and make the intention in your heart. Raise your hands to your ears, say Allahu Akbar, then fold your hands.",
            "কিবলামুখী হয়ে মনে মনে নিয়ত করুন। দুই হাত কান পর্যন্ত তুলে 'আল্লাহু আকবার' বলুন, তারপর হাত বাঁধুন।",
            listOf("rec_takbir")
        ),
        PrayerStep(
            2, "Standing (Qiyam) and reciting", "কিয়াম ও কিরাত",
            "Read Thana, then A'udhu billah and Bismillah, then Surah Al-Fatiha and say Amin quietly. Then read another surah or a few verses.",
            "সানা পড়ুন, তারপর আউযুবিল্লাহ ও বিসমিল্লাহ, এরপর সূরা ফাতিহা পড়ে আস্তে 'আমীন' বলুন। তারপর অন্য একটি সূরা বা কয়েকটি আয়াত পড়ুন।",
            listOf("rec_thana", "rec_taawwudh", "rec_bismillah", "rec_fatiha")
        ),
        PrayerStep(
            3, "Bowing (Ruku)", "রুকু",
            "Say Allahu Akbar and bow. Keep your back straight and hold your knees.",
            "'আল্লাহু আকবার' বলে রুকুতে যান। পিঠ সোজা রাখুন এবং দুই হাতে হাঁটু ধরুন।",
            listOf("rec_ruku")
        ),
        PrayerStep(
            4, "Standing up (Qawmah)", "কওমা (রুকু থেকে ওঠা)",
            "Rise saying Sami'Allahu liman hamidah, then stand fully straight and say Rabbana wa lakal-hamd.",
            "'সামিআল্লাহু লিমান হামিদাহ' বলে উঠুন, তারপর পুরো সোজা হয়ে দাঁড়িয়ে 'রব্বানা ওয়া লাকাল হামদ' বলুন।",
            listOf("rec_tasmi", "rec_tahmid")
        ),
        PrayerStep(
            5, "Prostration (Sujood)", "সিজদা",
            "Say Allahu Akbar and go down. Forehead and nose, both palms, both knees and your toes touch the ground.",
            "'আল্লাহু আকবার' বলে সিজদায় যান। কপাল ও নাক, দুই হাতের তালু, দুই হাঁটু এবং পায়ের আঙুল মাটিতে থাকবে।",
            listOf("rec_sujood")
        ),
        PrayerStep(
            6, "Sitting (Jalsa) and second Sujood", "জলসা ও দ্বিতীয় সিজদা",
            "Sit up calmly, then make the second sujood the same way.",
            "ধীরস্থিরভাবে উঠে বসুন, তারপর একইভাবে দ্বিতীয় সিজদা করুন।",
            listOf("rec_jalsa")
        ),
        PrayerStep(
            7, "Next rakat", "পরের রাকাত",
            "Stand up saying Allahu Akbar and repeat steps 2 to 6. Thana is read only in the first rakat.",
            "'আল্লাহু আকবার' বলে দাঁড়ান এবং ধাপ ২ থেকে ৬ আবার করুন। সানা শুধু প্রথম রাকাতে পড়বেন।"
        ),
        PrayerStep(
            8, "Sitting (Qa'dah)", "বৈঠক (কা'দা)",
            "After every second rakat, sit and read Tashahhud. In the last sitting, also read Durood Ibrahim and Dua Masura.",
            "প্রতি দুই রাকাত পর বসে তাশাহহুদ পড়ুন। শেষ বৈঠকে এর সাথে দরূদে ইবরাহীম ও দোয়া মাসূরা পড়ুন।",
            listOf("rec_tashahhud", "rec_durood", "rec_masura")
        ),
        PrayerStep(
            9, "Ending with Salam", "সালাম ফেরানো",
            "Turn your face to the right and then to the left, saying the salam each time.",
            "প্রথমে ডানে, তারপর বামে মুখ ফিরিয়ে প্রতিবার সালাম বলুন।",
            listOf("rec_salam")
        )
    )

    val wuduSteps: List<WuduStep> = listOf(
        WuduStep("Make the intention and say Bismillah.", "নিয়ত করে 'বিসমিল্লাহ' বলুন।"),
        WuduStep("Wash both hands up to the wrists, 3 times.", "দুই হাত কব্জি পর্যন্ত ৩ বার ধুয়ে নিন।"),
        WuduStep("Rinse your mouth, 3 times.", "৩ বার কুলি করুন।"),
        WuduStep("Rinse your nose, 3 times.", "৩ বার নাকে পানি দিয়ে পরিষ্কার করুন।"),
        WuduStep("Wash the whole face, hairline to chin and ear to ear, 3 times.", "চুলের গোড়া থেকে থুতনি এবং এক কান থেকে অন্য কান পর্যন্ত পুরো মুখ ৩ বার ধুয়ে নিন।", fard = true),
        WuduStep("Wash both arms up to and including the elbows, right first, 3 times.", "দুই হাত কনুইসহ ৩ বার ধুয়ে নিন, প্রথমে ডান হাত।", fard = true),
        WuduStep("Wipe your head once with wet hands, then wipe your ears.", "ভেজা হাতে একবার মাথা মাসেহ করুন, তারপর কান মাসেহ করুন।", fard = true),
        WuduStep("Wash both feet up to and including the ankles, right first, 3 times.", "দুই পা টাখনুসহ ৩ বার ধুয়ে নিন, প্রথমে ডান পা।", fard = true)
    )

    val rakats: List<RakatRow> = listOf(
        RakatRow("Fajr", "ফজর", 2, false, 2, 0, 0, 0),
        RakatRow("Dhuhr", "যোহর", 4, false, 4, 2, 0, 2),
        RakatRow("Asr", "আসর", 4, true, 4, 0, 0, 0),
        RakatRow("Maghrib", "মাগরিব", 0, false, 3, 2, 0, 2),
        RakatRow("Isha", "ইশা", 4, true, 4, 2, 3, 2),
        RakatRow("Jumu'ah", "জুমা", 4, false, 2, 6, 0, 0, "Sunnah after: 4 + 2", "পরের সুন্নত: ৪ + ২")
    )

    val mistakes: List<MistakeTip> = listOf(
        MistakeTip(
            "Rushing through Ruku and Sujood.", "রুকু ও সিজদায় তাড়াহুড়ো করা।",
            "Stay still in each position until you are calm.", "প্রতিটি অবস্থানে স্থির হয়ে তারপর পরের ধাপে যান।"
        ),
        MistakeTip(
            "Going to Sujood before standing fully straight after Ruku.", "রুকু থেকে পুরো সোজা না হয়েই সিজদায় যাওয়া।",
            "Stand completely upright for a moment first.", "আগে এক মুহূর্ত পুরো সোজা হয়ে দাঁড়ান।"
        ),
        MistakeTip(
            "Laying the forearms flat on the ground in Sujood.", "সিজদায় কনুই মাটিতে বিছিয়ে দেওয়া।",
            "Keep the elbows raised, palms on the ground.", "হাতের তালু মাটিতে রেখে কনুই উঁচু রাখুন।"
        ),
        MistakeTip(
            "Looking around or upward.", "এদিক-ওদিক বা উপরে তাকানো।",
            "Keep your eyes on the place of Sujood.", "সিজদার জায়গায় দৃষ্টি রাখুন।"
        ),
        MistakeTip(
            "Lifting both feet off the ground in Sujood.", "সিজদায় দুই পা মাটি থেকে তুলে ফেলা।",
            "Keep your toes pressed to the ground, facing the Qiblah.", "পায়ের আঙুল কিবলার দিকে মাটিতে লাগিয়ে রাখুন।"
        ),
        MistakeTip(
            "Moving before the Imam in congregation.", "জামাতে ইমামের আগে রুকু বা সিজদায় যাওয়া।",
            "Follow the Imam, right after him.", "ইমামের ঠিক পরে পরে অনুসরণ করুন।"
        )
    )
}
