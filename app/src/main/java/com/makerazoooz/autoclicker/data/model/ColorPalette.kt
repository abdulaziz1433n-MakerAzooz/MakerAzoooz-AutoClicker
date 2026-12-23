package com.makerazoooz.autoclicker.data.model

data class ColorSwatchOption(
    val nameAr: String,
    val argb: Long,
)

object ColorPalette {
    val fillPresets = listOf(
        ColorSwatchOption("كحلي عميق", 0xFF0A2A4A),
        ColorSwatchOption("أزرق ليلي", 0xFF0F2347),
        ColorSwatchOption("سماوي داكن", 0xFF0E7490),
        ColorSwatchOption("أزرق ملكي", 0xFF1D4ED8),
        ColorSwatchOption("أزرق كهربائي", 0xFF2563EB),
        ColorSwatchOption("فيروزي بحري", 0xFF0F766E),
        ColorSwatchOption("بنفسجي بارد", 0xFF4338CA),
        ColorSwatchOption("رمادي معدني", 0xFF1E293B),
    )

    val borderPresets = listOf(
        ColorSwatchOption("سماوي مضيء", 0xFF22D3EE),
        ColorSwatchOption("جليدي فاتح", 0xFF67E8F9),
        ColorSwatchOption("أزرق ناصع", 0xFF3B82F6),
        ColorSwatchOption("زمردي حديث", 0xFF10B981),
        ColorSwatchOption("سماوي ناعم", 0xFF38BDF8),
        ColorSwatchOption("كهرماني", 0xFFF59E0B),
        ColorSwatchOption("أبيض نقي", 0xFFE0F7FA),
        ColorSwatchOption("وردي نيون", 0xFFF43F5E),
    )

    fun toHexString(argb: Long): String {
        val rgb = argb and 0xFFFFFFL
        return "#%06X".format(rgb)
    }
}
