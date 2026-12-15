package com.codingkinetics.apistatuschecker

import android.os.Bundle
import androidx.compose.material3.Button
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.codingkinetics.apistatuschecker.ui.theme.APIStatusCheckerTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            APIStatusCheckerTheme {
                ApiStatusChecker()
            }
        }
    }
}

@Composable
fun ApiStatusChecker(viewModel: MainViewModel = viewModel()) {
    var url by remember { mutableStateOf("") }

    val drawerScope = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ModalNavigationDrawer(
        drawerContent = {
            ModalDrawerSheet {
                Text("API Status Checker", modifier = Modifier.padding(16.dp))
                HorizontalDivider()
                NavigationDrawerItem(
                    label = { Text(text = "Drawer Item") },
                    selected = false,
                    onClick = { /*TODO*/ }
                )
            }
        },
        modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize().padding()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(.30f)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Text(
                    text = "Api Status Checker",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
            }

            Spacer(Modifier.height(40.dp))

            Row {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Url: ") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.outline,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        cursorColor = MaterialTheme.colorScheme.outline,
                        focusedLabelColor = MaterialTheme.colorScheme.outline,
                        unfocusedLabelColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)

                    ),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Go,
                    ),
                    modifier = Modifier.padding(horizontal = 16.dp)
                        .weight(.70f)
                        .fillMaxWidth()
                )

                Button(
                    onClick = {
                        viewModel.ping(url)
                    },
                    modifier = Modifier
                        .padding(top = 16.dp, end = 16.dp)
                        .weight(.30f)
                ) {
                    Text(
                        text = "Go",
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
            Spacer(Modifier.height(48.dp))
            PingResult(uiState, Modifier.weight(1f))
        }
    }
}

@Composable
fun PingResult(uiState: PingState, modifier: Modifier) {
    val cornerShape = RoundedCornerShape(4.dp)
    val scrollState = rememberScrollState()
    
    val displayText = when (uiState) {
        is PingState.Success -> uiState.body
        is PingState.Failure -> uiState.message
        PingState.Idle -> ""
        PingState.Loading -> "Loading..."
    }

    val lines = remember(displayText) {
        if (displayText.isEmpty()) emptyList() else displayText.lines()
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth()
            .padding(16.dp)
            .clip(cornerShape)
            .border(1.dp, Color.Gray, cornerShape)
            .background(Color.White),
        contentPadding = PaddingValues(24.dp)
    ) {
        itemsIndexed(
            items = lines,
            key = { index, _ -> "${displayText.hashCode()}_$index" },
            contentType = { _, _ -> "response_line" }
        ) { _, line ->
            Text(
                text = line,
                color = Color.Black,
                modifier = Modifier
                    .fillMaxWidth()
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun StatusCheckerPreview() {
    APIStatusCheckerTheme {
        ApiStatusChecker()
    }
}