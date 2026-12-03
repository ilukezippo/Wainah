package com.ilukezippo.wainah.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.ilukezippo.wainah.core.recipe.Category
import com.ilukezippo.wainah.core.recipe.StoreRecipe
import java.math.BigDecimal
import java.math.RoundingMode

@Composable
fun isArabic(): Boolean = LocalConfiguration.current.locales[0].language == "ar"

@Composable
fun StoreRecipe.displayName(): String = if (isArabic()) nameAr else nameEn

@Composable
fun Category.displayName(): String = if (isArabic()) nameAr else nameEn

fun BigDecimal.kwd(): String = setScale(3, RoundingMode.HALF_UP).toPlainString()

@Composable
fun StoreLogo(store: StoreRecipe, size: Dp, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(size / 4)
    SubcomposeAsyncImage(
        model = store.logo,
        contentDescription = null,
        modifier = modifier.size(size).clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(size / 8),
        error = { Letter(store, size) },
        loading = { Letter(store, size) },
    )
}

@Composable
private fun Letter(store: StoreRecipe, size: Dp) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Text(store.nameEn.take(1).uppercase(), fontWeight = FontWeight.Bold, fontSize = (size.value / 2.6f).sp,
            color = MaterialTheme.colorScheme.primary)
    }
}


/** Returns a function that asks for the notification permission (Android 13+) if it isn't granted yet. */
@androidx.compose.runtime.Composable
fun rememberNotificationPermission(): () -> Unit {
    val context = androidx.compose.ui.platform.LocalContext.current
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }
    return {
        if (!com.ilukezippo.wainah.alerts.PriceWatchWorker.canNotify(context) && android.os.Build.VERSION.SDK_INT >= 33)
            launcher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    }
}
