package com.ilukezippo.wainah.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ilukezippo.wainah.R
import com.ilukezippo.wainah.ui.theme.Amber
import com.ilukezippo.wainah.ui.theme.Teal

/** Branded launch screen: logo + وينه؟ on the same teal as the system splash, so the hand-off is seamless. */
@Composable
fun SplashScreen() {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(Unit) { anim.animateTo(1f, tween(600)) }
    Box(Modifier.fillMaxSize().background(Teal), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(R.drawable.ic_launcher_fg), contentDescription = null,
                modifier = Modifier.size(180.dp).scale(0.85f + 0.15f * anim.value))
            Text("وينه؟", color = Color.White, fontSize = 52.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.alpha(anim.value))
            Spacer(Modifier.height(4.dp))
            Text("Wainah", color = Amber, fontSize = 18.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.alpha(anim.value))
        }
    }
}
