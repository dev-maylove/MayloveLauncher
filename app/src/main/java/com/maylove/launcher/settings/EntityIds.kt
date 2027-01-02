package com.maylove.launcher.settings

import java.util.UUID

/**
 * ID unik untuk tema dan folder. Waktu saja (currentTimeMillis) bisa kembar bila dua item dibuat
 * dalam milidetik yang sama (impor ganda, klik cepat), dan ID kembar membuat operasi rename/hapus
 * mengenai dua item sekaligus. Suffix acak menghilangkan tabrakan itu.
 */
fun newEntityId(prefix: String): String =
    "${prefix}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
