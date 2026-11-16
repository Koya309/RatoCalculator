package com.example.ratocalculator

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ratocalculator.navigation.CalculatorNavHost
import com.example.ratocalculator.navigation.NavigationDrawerContent
import kotlinx.coroutines.launch


@Composable
fun RatoCalculator() {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val subScreens = listOf(
        "trailing",
        "decimal",
        "about",
        "sideblock",
        "advancedprefix",
        "unitdisplaymode",
        "theme",
        "language",
        "reset_default"
    )
    val isSubScreen = currentRoute in subScreens

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Text(stringResource(R.string.menu), modifier = Modifier.padding(16.dp))
                HorizontalDivider()
                NavigationDrawerContent(
                    navController = navController,
                    drawerState = drawerState,
                    scope = scope
                )
            }
        }
    ) {
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            CalculatorNavHost(
                navController = navController,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (isSubScreen) {
                            Modifier.padding(top = 80.dp, start = 16.dp, end = 16.dp, bottom = 16.dp)
                        } else {
                            Modifier.fillMaxSize()
                        }
                    )
            )

            SmallFloatingActionButton(
                onClick = {
                    if (isSubScreen) {
                        navController.popBackStack()
                    } else {
                        scope.launch {
                            if (drawerState.isClosed) drawerState.open()
                            else drawerState.close()
                        }
                    }
                },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 16.dp, start = 16.dp), // ปรับระยะห่างจากขอบบน
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(
                    imageVector = if (isSubScreen) Icons.AutoMirrored.Filled.ArrowBack else Icons.Default.Menu,
                    contentDescription = if (isSubScreen) stringResource(R.string.back) else stringResource(R.string.menu)
                )
            }
        }
    }
}