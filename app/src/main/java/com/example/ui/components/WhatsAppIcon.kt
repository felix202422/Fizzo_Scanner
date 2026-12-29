package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

val WhatsAppBrandGreen = Color(0xFF25D366)

@Composable
fun WhatsAppIcon(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color? = null,
    contentDescription: String? = "WhatsApp"
) {
    if (tint != null) {
        Icon(
            painter = painterResource(id = R.drawable.ic_whatsapp_mono),
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier.size(size)
        )
    } else {
        Image(
            painter = painterResource(id = R.drawable.ic_whatsapp),
            contentDescription = contentDescription,
            modifier = modifier.size(size)
        )
    }
}
