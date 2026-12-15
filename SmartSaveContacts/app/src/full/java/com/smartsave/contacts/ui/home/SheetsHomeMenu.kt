package com.smartsave.contacts.ui.home

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartsave.contacts.R
import com.smartsave.contacts.navigation.Screen

/** Real implementation, compiled only into the "full" edition. Emits its own
 * divider so excluding it does not leave a stray separator behind. */
@Composable
fun SheetsMenuEntry(onNavigate: (String) -> Unit) {
    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
    MenuRow(
        icon = Icons.Filled.TableChart,
        title = stringResource(R.string.home_row_sheets),
        subtitle = stringResource(R.string.home_row_sheets_desc),
        onClick = { onNavigate(Screen.SheetsSync.route) },
    )
}
