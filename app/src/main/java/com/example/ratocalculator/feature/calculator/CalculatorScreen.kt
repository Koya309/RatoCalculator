package com.example.ratocalculator.feature.calculator

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.ratocalculator.R
import com.example.ratocalculator.core.database.HistoryEntity
import com.example.ratocalculator.core.theme.RatoCalculatorTheme
import com.example.ratocalculator.core.utils.LockScreenOrientation
import com.example.ratocalculator.settings.SettingsViewModel
import kotlinx.coroutines.launch

@Composable
fun CalculatorScreen(
    calculatorViewModel: CalculatorViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    var isLandscapeRequested by remember { mutableStateOf(false) }

    LockScreenOrientation(isLandscape = isLandscapeRequested)

    val uiState by calculatorViewModel.uiState.collectAsState()
    val historyItems by calculatorViewModel.historyList.collectAsState()
    val decimalPlaces by settingsViewModel.decimalPlaces.collectAsState(initial = 2)
    val removeTrailingZero by settingsViewModel.removeTrailingZero.collectAsState(initial = true)
    val isDegrees by settingsViewModel.isDegrees.collectAsState(initial = true)

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    // History Drawer
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    androidx.compose.runtime.LaunchedEffect(isLandscape) {
        drawerState.close()
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.fillMaxWidth(0.75f),
                drawerContainerColor = MaterialTheme.colorScheme.secondaryContainer
            ) {
                HistorySection(
                    historyItems = historyItems,
                    onItemClick = { item ->
                        calculatorViewModel.onHistoryItemClick(item)
                        scope.launch { drawerState.close() }
                    },
                    onClearHistory = {
                        calculatorViewModel.clearHistory()
                    }
                )
            }
        }
    ) {
        CalculatorContent(
            uiState = uiState,
            decimalPlaces = decimalPlaces,
            removeTrailingZero = removeTrailingZero,
            isDegrees = isDegrees,
            isLandscapeRequested = isLandscapeRequested,
            onButtonClick = { label ->
                calculatorViewModel.onButtonClick(
                    label,
                    decimalPlaces,
                    removeTrailingZero
                )
            },
            onHistoryClick = {
                scope.launch { drawerState.open() }
            },
            onRotateButtonClick = {
                isLandscapeRequested = !isLandscapeRequested
            },
        )
    }
}

@Composable
fun CalculatorContent(
    uiState: CalculatorState,
    decimalPlaces: Int,
    removeTrailingZero: Boolean,
    isDegrees: Boolean,
    isLandscapeRequested: Boolean,
    onButtonClick: (String) -> Unit,
    onRotateButtonClick: () -> Unit,
    onHistoryClick: () -> Unit
) {
    val windowInfo = LocalWindowInfo.current
    val density = LocalDensity.current
    val screenWidth = with(density) { windowInfo.containerSize.width.toDp().value }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val inputFontSize = (if (isLandscape) screenWidth * 0.035f else screenWidth * 0.080f).sp
    val resultFontSize = (if (isLandscape) screenWidth * 0.06f else screenWidth * 0.14f).sp

    val buttons = listOf(
        listOf("C", "+/-", "( )", "DEL"),
        listOf("7", "8", "9", "÷"),
        listOf("4", "5", "6", "×"),
        listOf("1", "2", "3", "-"),
        listOf("0", ".", "=", "+")
    )

    // Column หลักของหน้าจอ
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(16.dp)
    ) {
        // [TOP ROW] History + Rotate + FIX / TZ Status
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 50.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onHistoryClick) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = stringResource(R.string.history),
                    )
                }

                IconButton(onClick = onRotateButtonClick) {
                    Icon(
                        imageVector = Icons.Default.ScreenRotation,
                        contentDescription = "Rotate Screen",
                        tint = if (isLandscapeRequested) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .border(1.dp, Color(0xFFDEFF9A), RoundedCornerShape(6.dp))
                        .background(Color(0xFF1A241F))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isDegrees) "DEG" else "RAD",
                        color = Color(0xFFDEFF9A),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .border(1.dp, Color(0xFFDEFF9A), RoundedCornerShape(6.dp))
                        .background(Color(0xFF1A241F))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "FIX: $decimalPlaces",
                        color = Color(0xFFDEFF9A),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .border(
                            width = 1.dp,
                            color = if (removeTrailingZero) Color(0xFFDEFF9A) else Color.Gray,
                            shape = RoundedCornerShape(6.dp)
                        )
                        .background(if (removeTrailingZero) Color(0xFF1A241F) else Color.Transparent)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (removeTrailingZero) "ON" else "OFF",
                        color = if (removeTrailingZero) Color(0xFFDEFF9A) else Color.Gray,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Landscape and Portrait
        if (isLandscape) {
            // LAYOUT Landscape
            CalculatorDisplay(
                uiState = uiState,
                inputFontSize = inputFontSize,
                resultFontSize = resultFontSize,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.35f) // show 35%
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Sci and Normal
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.65f), // button 65%
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // for ScientificKeypad / Sliding Wing
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    // refuter ScientificKeypad(...)
                    ScientificKeypad(
                        onButtonClick = onButtonClick,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Left normal Keypad
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(6.dp) // down free size button
                ) {
                    buttons.forEach { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp) // down free size button
                        ) {
                            row.forEach { label ->
                                CalculatorButton(
                                    label = label,
                                    isLandscape = true, // Auto size button
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    onClick = { onButtonClick(label) }
                                )
                            }
                        }
                    }
                }
            }


        } else {
            // LAYOUT
            CalculatorDisplay(
                uiState = uiState,
                inputFontSize = inputFontSize,
                resultFontSize = resultFontSize,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                buttons.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        row.forEach { label ->
                            CalculatorButton(
                                label = label,
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f),
                                onClick = { onButtonClick(label) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CalculatorDisplay(
    uiState: CalculatorState,
    inputFontSize: androidx.compose.ui.unit.TextUnit,
    resultFontSize: androidx.compose.ui.unit.TextUnit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(Color.Gray, RoundedCornerShape(16.dp))
            .padding(horizontal = 20.dp, vertical = 8.dp), // ลด padding แนวตั้งให้พอดีกับกล่องที่เตี้ยลง
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = uiState.input.ifEmpty { " " },
            fontSize = inputFontSize,
            color = Color.Black,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        )
        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = uiState.result.ifEmpty { " " },
            fontSize = resultFontSize,
            color = Color.Black,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        )
    }
}

@Composable
fun CalculatorButton(
    label: String,
    modifier: Modifier = Modifier,
    isLandscape: Boolean = false, // 🟢 เพิ่มพารามิเตอร์เช็กแนวนอน (ค่าเริ่มต้น false ไม่กระทบของเดิม)
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (label in listOf("÷", "×", "-", "+", "=", "+/-"))
                colorResource(id = R.color.clear_button)
            else
                colorResource(id = R.color.operator_button),
            contentColor = Color.White
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        if (label == "DEL" || label == "backspace") {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Backspace,
                contentDescription = "Backspace",
                modifier = Modifier.size(if (isLandscape) 18.dp else 24.dp) // ย่อขนาดไอคอนตอนแนวนอน
            )
        } else {
            Text(
                text = label,
                fontSize = if (isLandscape) 16.sp else 22.sp, // ย่อขนาดตัวเลขบนปุ่มตอนแนวนอน
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun HistoryRow(item: HistoryEntity, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.End
    ) {
        Text(text = item.expression, color = Color.LightGray, fontSize = 16.sp)
        Text(text = item.result, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        HorizontalDivider(modifier = Modifier.padding(top = 8.dp), color = Color.DarkGray)
    }
}

@Composable
fun HistorySection(
    historyItems: List<HistoryEntity>,
    onItemClick: (HistoryEntity) -> Unit,
    onClearHistory: () -> Unit
) {
    var showClearDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("History", fontSize = 24.sp, color = Color.White)
            IconButton(
                onClick = { showClearDialog = true },
                enabled = historyItems.isNotEmpty()
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteSweep,
                    contentDescription = "Clear history",
                    tint = if (historyItems.isNotEmpty()) Color.White else Color.Gray
                )
            }
        }

        LazyColumn {
            items(historyItems, key = { it.id }) { item ->
                HistoryRow(item = item, onClick = { onItemClick(item) })
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear all history?") },
            text = { Text("All items will be deleted and cannot be recovered.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearHistory()
                    }
                ) {
                    Text("Clean")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("NO")
                }
            }
        )
    }
}

@Preview(showBackground = true)
@Composable
fun RatoCalculatorAppPreview() {
    RatoCalculatorTheme {
        CalculatorContent(
            uiState = CalculatorState(input = "10+5", result = "15"),
            decimalPlaces = 2,
            removeTrailingZero = true,
            isDegrees = true,
            isLandscapeRequested = false,
            onButtonClick = {},
            onHistoryClick = {},
            onRotateButtonClick = {}
        )
    }
}