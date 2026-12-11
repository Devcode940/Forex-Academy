package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CardNavy
import com.example.ui.theme.PrimaryGold
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onNavigateToAdmin: () -> Unit,
    onNavigateToSubscription: () -> Unit = {},
    onNavigateToTutor: () -> Unit = {}
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Student Profile & Account", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceNavy)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CardNavy),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = RoundedCornerShape(32.dp),
                            color = PrimaryGold,
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("FA", color = SurfaceNavy, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Alex Trader", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("alex.trader@forexacademy.com", color = TextMuted, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = PrimaryGold.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text("VIP Member", color = PrimaryGold, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(title = "Streak", value = "7 Days", icon = Icons.Default.LocalFireDepartment, modifier = Modifier.weight(1f))
                    StatCard(title = "Completed", value = "14 Lessons", icon = Icons.Default.CheckCircle, modifier = Modifier.weight(1f))
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SurfaceNavy),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Account & Platform Tools", color = PrimaryGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Button(
                            onClick = onNavigateToSubscription,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = CardNavy),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.WorkspacePremium, contentDescription = "Membership", tint = PrimaryGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Membership & VIP Plans", color = TextWhite, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onNavigateToTutor,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = CardNavy),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.SmartToy, contentDescription = "AI Tutor", tint = PrimaryGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open AI Forex Tutor", color = TextWhite, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onNavigateToAdmin,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGold),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = "CMS", tint = SurfaceNavy)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Admin CMS Studio", color = SurfaceNavy, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatCard(title: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = CardNavy),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = title, tint = PrimaryGold, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(title, color = TextMuted, fontSize = 12.sp)
        }
    }
}
