package com.example.unrepost;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

final class RepostKeywords {
    private RepostKeywords() {}
    // Hanya label pembatalan yang spesifik; jangan tambahkan label umum seperti "Repost".
    static final List<String> CANCEL_LABELS = Arrays.asList(
        "batalkan repost", "batalkan posting ulang", "batalkan postingan ulang",
        "hapus repost", "hapus postingan ulang",
        "remove repost", "undo repost", "un-repost", "取消转发"
    );

    static boolean isCancelLabel(CharSequence value) {
        if (value == null) return false;
        String normalized = value.toString().trim().toLowerCase(Locale.ROOT);
        for (String label : CANCEL_LABELS) {
            if (normalized.equals(label)) return true;
        }
        return false;
    }
}
