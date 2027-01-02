package id.kkn.tanisehat.shared

internal val PlantType.coverage get() = when (this) {
    PlantType.JAGUNG -> "Model membandingkan ${Disease.forPlant(this).size} kondisi daun jagung, termasuk Daun Sehat."
    PlantType.PADI -> "Model padi eksperimental membandingkan ${Disease.forPlant(this).size} kondisi padi, meliputi 8 penyakit, 1 hama dan 1 kondisi sehat."
}

internal val PlantType.photoTip get() = when (this) {
    PlantType.JAGUNG -> "Dekatkan kamera hingga bagian daun jagung yang diperiksa memenuhi bingkai."
    PlantType.PADI -> "Dekatkan kamera hingga bagian daun padi yang diperiksa memenuhi bingkai. Untuk gejala pada pelepah bawah atau leher malai, arahkan kamera ke bagian tersebut."
}

internal val PlantType.previewTip get() = when (this) {
    PlantType.JAGUNG -> "Pastikan permukaan daun jagung terlihat jelas, tajam, dan memenuhi sebagian besar foto."
    PlantType.PADI -> "Pastikan daun padi atau bagian yang diperiksa terlihat jelas dan tajam."
}

internal const val FOCUS_TIP = "Gunakan cahaya yang cukup. Mundur sedikit jika kamera sulit fokus dan kurangi latar belakang yang terlihat."

internal const val FIELD_NOTE = "Daun kuning, layu atau kering juga bisa disebabkan kekurangan air atau gangguan hara. " +
    "Aplikasi belum mengenali kekeringan. Konfirmasikan gejala dengan penyuluh sebelum bertindak. Jangan menyemprot hanya berdasarkan foto."
