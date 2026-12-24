package altera.edu.app.feature.learning

object LearningDummyData {
    fun contentFor(subjectId: String): SubjectLearningContent = when (subjectId) {
        "PU" -> pu(); "PPU" -> ppu(); "PBM" -> pbm(); "PK" -> pk(); "LBI" -> lbi(); "LBE" -> lbe(); else -> pm()
    }
    private fun q(id:String,n:Int,text:String,options:List<String>,correct:Int,exp:String,diff:String="sedang") =
        LearningQuestionModel(id,n,text,options,correct,exp,diff)

    private fun pu() = SubjectLearningContent("PU",
        LearningMaterial("Dasar Penalaran Umum: Pola dan Hubungan","Memahami cara membaca pola, hubungan, dan kesimpulan logis secara bertahap.",
            "Penalaran umum menguji cara kamu menarik kesimpulan dari informasi. Kuncinya membaca hubungan antarpernyataan dengan tenang.\n\nLangkah sederhana:\n1. Baca semua informasi dan tandai fakta penting.\n2. Cari hubungan: sebab-akibat, urutan, perbandingan, atau pola.\n3. Uji pilihan jawaban dengan fakta, bukan perasaan.\n\nUntuk silogisme, pastikan kesimpulan pasti benar berdasarkan premis.",
            "Contoh: Silogisme sederhana","Semua siswa ALTERA rajin belajar.\nRani adalah siswa ALTERA.\nKesimpulan yang tepat adalah...",
            "Premis 1: semua siswa ALTERA -> rajin belajar.\nPremis 2: Rani termasuk siswa ALTERA.\nMaka Rani pasti rajin belajar.",
            listOf("Fokus pada fakta, bukan asumsi.","Kesimpulan logis harus pasti benar.","Eliminasi pilihan yang terlalu jauh dari premis."),
            "Penalaran umum melatih ketelitian membaca hubungan informasi. Kerjakan runtut: pahami premis, cek hubungan, lalu pilih kesimpulan yang pasti."),
        LearningMaterial("Strategi Cepat Penalaran Umum","Menguatkan akurasi dan kecepatan saat menghadapi pola dan logika UTBK.",
            "Kenali tipe soal lebih cepat: silogisme, analogi, pola, atau analisis argumen.\n\nStrategi kunci:\n- Ubah kalimat ke bentuk ringkas.\n- Gunakan eliminasi cepat untuk opsi yang melanggar premis.\n- Cek pola secara konsisten sebelum memilih.\n- Waspadai jebakan: jawaban benar tapi tidak ditanyakan.",
            "Contoh: Analisis argumen","Jika hujan deras, jalanan macet. Jalanan tidak macet. Kesimpulan paling tepat?",
            "Bentuk logika: jika P maka Q. Diketahui tidak Q, maka tidak P (modus tollens). Jadi, hujan deras tidak terjadi.",
            listOf("Kenali bentuk logika umum.","Prioritaskan eliminasi opsi mustahil.","Jangan tambah asumsi baru."),
            "Kecepatan PU datang dari pengenalan pola soal. Gunakan bentuk logika ringkas dan eliminasi tegas."),
        listOf(
            q("PU-1",1,"Semua peserta bimbel rutin berlatih soal. Dimas adalah peserta bimbel. Kesimpulan yang tepat adalah...", listOf("Dimas mungkin berlatih soal","Dimas rutin berlatih soal","Dimas bukan peserta bimbel","Semua yang berlatih soal adalah peserta bimbel"),1,"Karena Dimas termasuk peserta bimbel, maka ia rutin berlatih soal."),
            q("PU-2",2,"Jika listrik padam, maka lampu mati. Lampu tidak mati. Kesimpulan yang tepat adalah...", listOf("Listrik padam","Listrik tidak padam","Lampu rusak","Tidak dapat disimpulkan"),1,"Modus tollens: jika P maka Q, tidak Q, berarti tidak P."),
            q("PU-3",3,"Pola bilangan: 2, 4, 8, 16, ... Bilangan berikutnya adalah...", listOf("18","20","24","32"),3,"Pola dikali 2 setiap langkah, sehingga 16 x 2 = 32."),
            q("PU-4",4,"Semua mamalia bernapas dengan paru-paru. Paus adalah mamalia. Maka...", listOf("Paus bernapas dengan insang","Paus bernapas dengan paru-paru","Semua hewan laut adalah mamalia","Paus tidak bernapas"),1,"Paus termasuk mamalia sehingga bernapas dengan paru-paru."),
            q("PU-5",5,"Sebagian siswa suka matematika. Semua yang suka matematika rajin berlatih. Kesimpulan yang pasti benar adalah...", listOf("Semua siswa rajin berlatih","Sebagian siswa rajin berlatih","Tidak ada siswa yang rajin berlatih","Sebagian siswa tidak suka matematika"),1,"Sebagian siswa yang suka matematika pasti termasuk yang rajin berlatih.","mudah")
        )
    )

    private fun ppu() = SubjectLearningContent("PPU",
        LearningMaterial("Memahami Isi Bacaan dengan Tepat","Mampu menemukan ide pokok, makna kata, dan informasi tersurat dalam teks.",
            "PPU menilai bagaimana kamu memahami bacaan. Fokus pada apa yang tertulis.\n\nLangkah dasar:\n- Baca paragraf pertama untuk menangkap topik.\n- Cari kalimat utama setiap paragraf.\n- Bedakan fakta (tersurat) dan simpulan (tersirat).",
            "Contoh: Ide pokok","Sebuah paragraf menjelaskan manfaat tidur cukup bagi konsentrasi belajar. Ide pokoknya adalah...",
            "Ide pokok adalah gagasan utama: manfaat tidur cukup bagi konsentrasi belajar.",
            listOf("Ide pokok = gagasan utama paragraf.","Gunakan konteks untuk makna kata.","Jawaban harus didukung teks."),
            "PPU melatih pemahaman bacaan. Pegang teks sebagai acuan utama saat memilih jawaban."),
        LearningMaterial("Strategi PPU: Cepat tapi Akurat","Menjawab soal PPU dengan teknik scanning dan verifikasi bukti teks.",
            "Gunakan scanning: cari kata kunci pertanyaan di teks, lalu baca kalimat di sekitarnya.\n\nHindari pilihan yang benar secara umum tetapi tidak didukung paragraf.",
            "Contoh: Pernyataan tersirat","Jika penulis menekankan dampak buruk begadang, sikap penulis cenderung...",
            "Penulis menekankan dampak buruk berarti tidak menyetujui begadang. Simpulan diambil dari nada dan bukti teks.",
            listOf("Pakai kata kunci untuk menemukan bukti.","Cek kesesuaian pilihan dengan kalimat pendukung.","Waspadai opsi di luar isi teks."),
            "Temukan bukti teks sebelum memilih jawaban."),
        listOf(
            q("PPU-1",1,"Tujuan utama membaca cepat (scanning) adalah...", listOf("Menghafal seluruh isi teks","Menemukan informasi tertentu dengan cepat","Menilai gaya bahasa penulis","Mengubah isi teks"),1,"Scanning digunakan untuk menemukan informasi spesifik secara cepat."),
            q("PPU-2",2,"Makna kata ditentukan paling tepat dengan cara...", listOf("Menebak tanpa membaca kalimat","Melihat konteks kalimat","Memilih arti terpanjang","Mengabaikan paragraf"),1,"Konteks kalimat membantu menentukan makna kata yang sesuai."),
            q("PPU-3",3,"Kalimat utama biasanya berisi...", listOf("Contoh kecil","Gagasan pokok paragraf","Istilah asing","Humor penulis"),1,"Kalimat utama memuat gagasan pokok."),
            q("PPU-4",4,"Simpulan yang baik harus...", listOf("Berdasarkan bukti dalam teks","Berdasarkan opini pribadi","Selalu lebih panjang","Menggunakan kata sulit"),0,"Simpulan harus didukung informasi dari teks."),
            q("PPU-5",5,"Jika teks menjelaskan langkah-langkah, jenis teks tersebut cenderung...", listOf("Narasi","Prosedur","Puisi","Dialog"),1,"Langkah-langkah menunjukkan teks prosedur.")
        )
    )

    private fun pbm() = SubjectLearningContent("PBM",
        LearningMaterial("Dasar Pemahaman Bacaan dan Menulis","Memahami kaidah ejaan, tanda baca, dan keefektifan kalimat.",
            "PBM menguji kemampuan memperbaiki dan memahami kalimat.\n\nPrinsip kalimat efektif:\n- Jelas subjek dan predikatnya.\n- Tidak boros kata.\n- Logis dan mudah dipahami.\n- Menggunakan ejaan yang sesuai kaidah.",
            "Contoh: Kalimat efektif","Pilih kalimat yang lebih efektif: (A) Para siswa-siswa sedang belajar. (B) Para siswa sedang belajar.",
            "Pilihan B lebih efektif karena tidak mengulang bentuk jamak 'para' dan 'siswa-siswa'.",
            listOf("Hindari kata mubazir.","Pastikan struktur kalimat lengkap.","Periksa ejaan dan tanda baca."),
            "Kalimat efektif itu jelas, hemat, dan sesuai kaidah."),
        LearningMaterial("Strategi PBM: Edit Cepat","Mendeteksi kesalahan bahasa dan memperbaiki kalimat dengan cepat.",
            "Cek cepat 4 hal: ejaan, tanda baca, diksi, dan struktur kalimat.\n\nPerhatikan kepaduan antar kalimat. Jika dua opsi mirip, pilih yang paling ringkas dan tidak ambigu.",
            "Contoh: Kepaduan paragraf","Kalimat penjelas harus ... dengan kalimat utama.",
            "Kalimat penjelas harus mendukung dan padu dengan kalimat utama agar paragraf koheren.",
            listOf("Cek 4 aspek: ejaan, tanda baca, diksi, struktur.","Pilih kalimat paling jelas dan padu.","Hindari ambiguitas."),
            "PBM akselerasi butuh mata editor: cepat menemukan bagian tidak efektif lalu memilih perbaikan tepat."),
        listOf(
            q("PBM-1",1,"Kalimat yang efektif adalah...", listOf("Dia naik ke atas panggung.","Dia naik panggung.","Dia naik ke atas ke panggung.","Dia naik ke atas panggung atas."),1,"'Naik' sudah bermakna ke atas, jadi cukup 'naik panggung'."),
            q("PBM-2",2,"Tanda baca yang tepat untuk mengakhiri kalimat pernyataan adalah...", listOf("Tanda tanya","Tanda seru","Titik","Koma"),2,"Kalimat pernyataan diakhiri tanda titik."),
            q("PBM-3",3,"Kata baku yang tepat adalah...", listOf("Aktifitas","Aktivitas","Aktipitas","Aktive"),1,"Bentuk baku adalah 'aktivitas'."),
            q("PBM-4",4,"Kalimat padu dalam paragraf harus...", listOf("Tidak berhubungan","Mendukung ide pokok","Sangat panjang","Menggunakan bahasa asing"),1,"Kalimat padu mendukung ide pokok paragraf."),
            q("PBM-5",5,"Fungsi utama tanda koma adalah...", listOf("Mengakhiri paragraf","Memberi jeda/pemisah dalam kalimat","Mengganti huruf kapital","Menandai judul"),1,"Koma berfungsi sebagai pemisah atau penanda jeda.")
        )
    )

    private fun pk() = SubjectLearningContent("PK",
        LearningMaterial("Dasar Pengetahuan Kuantitatif","Memahami operasi hitung dasar dan cara menerapkannya pada soal.",
            "PK menguji kemampuan berhitung dan logika kuantitatif.\n\nLangkah aman:\n1. Pahami apa yang ditanya.\n2. Tulis data penting.\n3. Pilih operasi hitung yang sesuai.\n4. Hitung pelan dan cek hasil.",
            "Contoh: Persentase","Harga buku Rp80.000 mendapat diskon 25%. Harga setelah diskon adalah...",
            "Diskon = 25% x 80.000 = 20.000. Harga akhir = 80.000 - 20.000 = 60.000.",
            listOf("Pahami pertanyaan sebelum menghitung.","Ubah persen/pecahan dengan benar.","Selalu cek ulang hasil."),
            "PK butuh ketelitian. Pahami data, pilih operasi yang tepat, lalu verifikasi jawaban."),
        LearningMaterial("Strategi Cepat PK","Menyelesaikan soal kuantitatif dengan efisien dan minim kesalahan hitung.",
            "Gunakan estimasi untuk mempersempit pilihan, lalu hitung tepat saat perlu. Samakan bentuk bilangan sebelum membandingkan.\n\nIngat: rata-rata = jumlah data / banyak data.",
            "Contoh: Rata-rata","Nilai tiga ulangan adalah 70, 80, 90. Rata-ratanya adalah...",
            "Rata-rata = (70 + 80 + 90) / 3 = 240 / 3 = 80.",
            listOf("Gunakan estimasi untuk cek kewajaran jawaban.","Samakan bentuk bilangan sebelum membandingkan.","Hafal rumus dasar yang sering muncul."),
            "Akselerasi PK menggabungkan estimasi dan hitung tepat."),
        listOf(
            q("PK-1",1,"Hasil dari 12 x 3 + 6 adalah...", listOf("42","54","30","36"),0,"Kerjakan perkalian dulu: 12x3=36, lalu +6 = 42.","mudah"),
            q("PK-2",2,"Nilai 25% dari 200 adalah...", listOf("25","40","50","75"),2,"25% = 25/100, sehingga 25/100 x 200 = 50."),
            q("PK-3",3,"Jika x + 7 = 15, maka x = ...", listOf("6","7","8","9"),2,"x = 15 - 7 = 8."),
            q("PK-4",4,"Rata-rata dari 6, 8, 10 adalah...", listOf("7","8","9","10"),1,"(6+8+10)/3 = 24/3 = 8."),
            q("PK-5",5,"Bentuk pecahan dari 0,5 adalah...", listOf("1/5","1/2","2/5","5/2"),1,"0,5 sama dengan 1/2.")
        )
    )

    private fun lbi() = SubjectLearningContent("LBI",
        LearningMaterial("Dasar Literasi Bahasa Indonesia","Memahami informasi, makna, dan pesan dalam teks berbahasa Indonesia.",
            "Literasi Bahasa Indonesia menekankan pemahaman mendalam terhadap teks.\n\nBiasakan bertanya saat membaca:\n- Apa topik utama teks?\n- Informasi apa yang didukung bukti?\n- Apa maksud penulis menulis teks ini?",
            "Contoh: Menemukan informasi","Jika teks menyebutkan 'membaca 20 menit setiap hari meningkatkan kosakata', informasi pentingnya adalah...",
            "Informasi pentingnya adalah kebiasaan membaca 20 menit per hari dapat meningkatkan kosakata.",
            listOf("Bedakan fakta dan opini.","Cari bukti kalimat pendukung.","Pahami tujuan penulis."),
            "LBI melatih memahami dan mengevaluasi teks. Selalu kaitkan jawaban dengan isi teks."),
        LearningMaterial("Strategi LBI: Evaluasi Teks","Menganalisis teks lebih cepat dengan fokus pada bukti dan tujuan penulis.",
            "Gunakan teknik: baca pertanyaan dulu, lalu cari bukti. Untuk soal sikap/tujuan penulis, perhatikan pilihan kata, data, dan penekanan argumen.",
            "Contoh: Tujuan penulis","Teks yang memaparkan bahaya sampah plastik dan mengajak mengurangi penggunaannya bertujuan untuk...",
            "Tujuannya mengajak pembaca mengurangi penggunaan sampah plastik.",
            listOf("Baca pertanyaan, lalu cari bukti.","Perhatikan nada dan pilihan kata.","Pilih jawaban yang paling didukung teks."),
            "LBI akselerasi berfokus pada bukti dan inferensi."),
        listOf(
            q("LBI-1",1,"Fakta adalah pernyataan yang...", listOf("Hanya perasaan penulis","Dapat dibuktikan kebenarannya","Tidak perlu bukti","Selalu berupa ajakan"),1,"Fakta dapat dibuktikan kebenarannya."),
            q("LBI-2",2,"Opini ditandai dengan adanya...", listOf("Data angka pasti","Pendapat atau penilaian","Tanggal kejadian","Nama tempat resmi"),1,"Opini berisi pendapat/penilaian seseorang."),
            q("LBI-3",3,"Langkah awal memahami teks panjang adalah...", listOf("Membaca acak","Menentukan topik/ide utama","Menghafal semua kalimat","Melewati paragraf awal"),1,"Menentukan topik membantu memahami isi teks."),
            q("LBI-4",4,"Tujuan teks persuasif adalah...", listOf("Menghibur","Mengajak atau memengaruhi pembaca","Mencatat data saja","Menjelaskan langkah teknis mesin"),1,"Teks persuasif bertujuan mengajak/memengaruhi."),
            q("LBI-5",5,"Jawaban soal literasi sebaiknya didasarkan pada...", listOf("Perasaan pembaca","Isi dan bukti dalam teks","Pendapat teman","Judul saja tanpa isi"),1,"Jawaban harus didukung isi teks.")
        )
    )

    private fun lbe() = SubjectLearningContent("LBE",
        LearningMaterial("Basic English Literacy: Reading for Meaning","Understand main ideas and key details in short English texts.",
            "English literacy focuses on understanding meaning. You do not need to translate every word.\n\nSimple steps:\n- Read the question first.\n- Find keywords in the text.\n- Read the sentence around the keywords.\n- Choose the answer supported by the text.",
            "Example: Main idea","A text explains that regular exercise improves mood and health. What is the main idea?",
            "The main idea is that regular exercise gives benefits for mood and health.",
            listOf("Do not translate word by word.","Use keywords to locate evidence.","The best answer is supported by the text."),
            "English literacy is about meaning. Focus on keywords, context, and evidence from the text."),
        LearningMaterial("English Literacy Strategy: Evidence First","Answer English literacy questions faster with context and elimination.",
            "Identify the question type: main idea, detail, vocabulary in context, or writer's purpose.\n\nUse elimination: remove options not mentioned, too extreme, or not supported by evidence.",
            "Example: Vocabulary in context","The word 'crucial' in 'Sleep is crucial for memory' is closest in meaning to...",
            "In that context, 'crucial' means very important.",
            listOf("Check question type first.","Match options with text evidence.","Use context for difficult words."),
            "Work efficiently: find evidence, eliminate wrong options, and choose the answer that fits the context."),
        listOf(
            q("LBE-1",1,"What is the main idea of a paragraph?", listOf("A small example","The most important point","A difficult word","The last sentence only"),1,"The main idea is the most important point of the paragraph."),
            q("LBE-2",2,"The word 'beneficial' is closest in meaning to...", listOf("Harmful","Useful","Boring","Expensive"),1,"'Beneficial' means useful or giving benefit."),
            q("LBE-3",3,"If a text gives steps, its purpose is most likely to...", listOf("Explain how to do something","Tell a joke","Describe a poem","Hide information"),0,"Step-by-step text usually explains how to do something."),
            q("LBE-4",4,"A detail question asks about...", listOf("The writer's favorite color","Specific information in the text","A random opinion","The title font"),1,"Detail questions ask for specific information stated in the text."),
            q("LBE-5",5,"When you don't know a word, you should...", listOf("Stop reading","Guess without context","Use the context around it","Skip the whole text"),2,"Context helps you understand an unfamiliar word.")
        )
    )

    private fun pm() = SubjectLearningContent("PM",
        LearningMaterial("Dasar Penalaran Matematika","Memahami cara menerjemahkan masalah sehari-hari ke bentuk matematika.",
            "Penalaran matematika menguji kemampuan memahami masalah kontekstual.\n\nLangkah dasar:\n1. Identifikasi informasi yang diketahui.\n2. Tentukan apa yang ditanyakan.\n3. Buat model matematika sederhana.\n4. Hitung dan cek apakah jawabannya masuk akal.",
            "Contoh: Soal kontekstual","Satu kotak berisi 12 pensil. Berapa pensil dalam 3 kotak?",
            "Model: jumlah pensil = 12 x 3. Hasil: 36 pensil.",
            listOf("Ubah cerita menjadi model matematika.","Periksa satuan dan konteks.","Cek kewajaran jawaban."),
            "Penalaran matematika dimulai dari memahami cerita soal, lalu menerjemahkannya ke operasi hitung yang tepat."),
        LearningMaterial("Strategi Penalaran Matematika","Menyelesaikan soal kontekstual dengan model cepat dan pengecekan logis.",
            "Fokus pada hubungan antarvariabel. Tuliskan rumus singkat sebelum menghitung.\n\nContoh: Total = harga satuan x jumlah. Kecepatan = jarak / waktu.",
            "Contoh: Kecepatan","Seseorang menempuh jarak 60 km dalam 2 jam. Kecepatan rata-ratanya adalah...",
            "Kecepatan = 60 / 2 = 30 km/jam.",
            listOf("Tulis rumus inti dulu.","Gunakan satuan yang konsisten.","Eliminasi jawaban tidak masuk akal."),
            "Akselerasi PM menuntut model yang tepat dan cek logis."),
        listOf(
            q("PM-1",1,"Satu paket berisi 6 buku. Jumlah buku dalam 4 paket adalah...", listOf("10","18","24","30"),2,"6 x 4 = 24.","mudah"),
            q("PM-2",2,"Jika jarak 90 km ditempuh dalam 3 jam, kecepatan rata-ratanya adalah...", listOf("20 km/jam","25 km/jam","30 km/jam","35 km/jam"),2,"Kecepatan = 90/3 = 30 km/jam."),
            q("PM-3",3,"Harga 1 pulpen Rp5.000. Harga 7 pulpen adalah...", listOf("Rp30.000","Rp35.000","Rp40.000","Rp45.000"),1,"5.000 x 7 = 35.000."),
            q("PM-4",4,"Sebuah kelas punya 20 siswa. Jika 50% hadir, jumlah siswa hadir adalah...", listOf("5","10","15","20"),1,"50% dari 20 adalah 10."),
            q("PM-5",5,"Jika 3x = 18, maka nilai x adalah...", listOf("3","5","6","9"),2,"x = 18/3 = 6.")
        )
    )
}
