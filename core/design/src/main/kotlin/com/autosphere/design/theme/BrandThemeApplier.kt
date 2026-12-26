package com.autosphere.design.theme

import android.content.Context
import android.util.TypedValue
import androidx.annotation.AttrRes
import androidx.annotation.StyleRes
import com.autosphere.design.R
import com.autosphere.domain.profile.BrandIdentity

/** Maps domain {@link BrandIdentity} personas to Material 3 theme overlays and resolves attr colors. */
object BrandThemeApplier {
    @StyleRes
    fun themeResFor(identity: BrandIdentity): Int = when (identity) {
        BrandIdentity.STUDIO_GOLD -> R.style.Theme_AutoSphere_StudioGold
        BrandIdentity.SPORT_CRIMSON -> R.style.Theme_AutoSphere_SportCrimson
        BrandIdentity.ELECTRIC_ICE -> R.style.Theme_AutoSphere_ElectricIce
    }

    fun resolveColor(context: Context, @AttrRes attrRes: Int): Int {
        val typedValue = TypedValue()
        context.theme.resolveAttribute(attrRes, typedValue, true)
        return typedValue.data
    }
}
