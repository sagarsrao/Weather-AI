package com.example.myapplication.ui.weather

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.myapplication.model.StateProfile

/**
 * Friendly guide card shown above the weather so voice answers about a state have matching UI.
 */
@Composable
fun StateProfileSection(profile: StateProfile) {
    Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "About ${profile.stateName}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = profile.knownFor.replaceFirstChar { it.uppercase() } + ".",
                style = MaterialTheme.typography.bodyLarge
            )
            HorizontalDivider()
            ProfileRow("Capital", profile.capital)
            ProfileRow("Best time to visit", profile.bestTime)
            ProfileRow("Languages", profile.languages)
            ProfileRow("Food to try", profile.cuisine)
            ProfileRow("Festivals", profile.festivals)
            ProfileRow("Must-see places", profile.placesText)
            Text(
                text = "Fun fact: ${profile.funFact}.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ProfileRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            modifier = Modifier.weight(LABEL_WEIGHT),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            modifier = Modifier.weight(VALUE_WEIGHT),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

private const val LABEL_WEIGHT = 0.4f
private const val VALUE_WEIGHT = 0.6f
