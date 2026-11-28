package com.onhandrecipes.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.onhandrecipes.mobile.ui.theme.Amber
import com.onhandrecipes.mobile.ui.theme.Cream
import com.onhandrecipes.mobile.ui.theme.CreamFaint
import com.onhandrecipes.mobile.ui.theme.CreamMuted
import com.onhandrecipes.mobile.ui.theme.Leaf
import com.onhandrecipes.mobile.ui.theme.Outline
import com.onhandrecipes.mobile.ui.theme.Terracotta

/** Back arrow row shared by the "inside the ingredients" and "food history" screens. */
@Composable
fun DocTopBar(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Cream)
        }
    }
}

/** A section heading with a hairline rule above it. */
@Composable
fun DocSectionTitle(text: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
        HorizontalDivider(color = Outline)
        Spacer(Modifier.height(14.dp))
        Text(text, style = MaterialTheme.typography.headlineSmall, color = Cream)
    }
}

/** Label above a paragraph, used inside ingredient cards. */
@Composable
fun LabeledField(
    label: String,
    value: String,
    accent: Color = Amber,
    modifier: Modifier = Modifier,
) {
    if (value.isBlank()) return
    Column(modifier.fillMaxWidth().padding(top = 10.dp)) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = accent)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = CreamMuted)
    }
}

/** A bullet line with a small accent dot. */
@Composable
fun BulletLine(text: String, accent: Color = Amber, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 5.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier
                .padding(top = 8.dp)
                .size(6.dp)
                .clip(RoundedCornerShape(50))
                .background(accent),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = CreamMuted,
            modifier = Modifier.weight(1f),
        )
    }
}

/** A small rounded chip of text. */
@Composable
fun InfoChip(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = CreamMuted)
    }
}

/** Uppercase kicker + serif title + optional standfirst, the doc screens' masthead. */
@Composable
fun DocHeader(kicker: String, title: String, standfirst: String = "") {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
        Kicker(kicker)
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.displaySmall, color = Cream)
        if (standfirst.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(standfirst, style = MaterialTheme.typography.bodyLarge, color = CreamMuted)
        }
    }
}

/** Colour used for the "bad for" line. */
val Caution: Color = Terracotta

/** Colour used for the "good for" line. */
val Good: Color = Leaf

/** Muted colour for de-emphasised text. */
val Faint: Color = CreamFaint

/** Alignment helper re-exported for the doc screens. */
val DocRowArrangement = Arrangement.spacedBy(10.dp)
