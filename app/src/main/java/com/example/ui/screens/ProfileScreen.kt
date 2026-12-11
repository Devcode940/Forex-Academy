package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserSession
import com.example.ui.theme.CardNavy
import com.example.ui.theme.PrimaryGold
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    session: UserSession = UserSession(),
    completedLessons: Int = 0,
    totalLessons: Int = 0,
    isAuthConfigured: Boolean = false,
    isAuthBusy: Boolean = false,
    authStatus: String? = null,
    onSignIn: (email: String, password: String) -> Unit = { _, _ -> },
    onSignUp: (email: String, password: String) -> Unit = { _, _ -> },
    onSignOut: () -> Unit = {},
    onNavigateToAdmin: () -> Unit,
    onNavigateToSubscription: () -> Unit = {},
    onNavigateToTutor: () -> Unit = {}
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isSignUpMode by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Account", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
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
                                val initials = session.displayName
                                    .trim()
                                    .split(Regex("\\s+"))
                                    .filter { it.isNotBlank() }
                                    .take(2)
                                    .map { it.first().uppercaseChar() }
                                    .joinToString("")
                                    .ifBlank { "G" }
                                Text(initials, color = SurfaceNavy, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            session.displayName.ifBlank { "Guest" },
                            color = TextWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            session.email ?: if (session.isAuthenticated) "Signed in" else "Sign in to sync your profile",
                            color = TextMuted,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val badge = when {
                            session.role.canAccessAdminCms -> session.role.name.replace('_', ' ')
                            session.isAuthenticated -> "MEMBER"
                            else -> "GUEST"
                        }
                        Surface(
                            color = PrimaryGold.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                badge,
                                color = PrimaryGold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(
                        title = "Completed",
                        value = "$completedLessons / $totalLessons",
                        icon = Icons.Default.CheckCircle,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Progress",
                        value = if (totalLessons > 0) "${((completedLessons.toFloat() / totalLessons) * 100).toInt()}%" else "0%",
                        icon = Icons.Default.TrendingUp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SurfaceNavy),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Account access", color = PrimaryGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)

                        if (session.isAuthenticated) {
                            Text(
                                "Signed in as ${session.email ?: session.displayName}.",
                                color = TextWhite,
                                fontSize = 13.sp
                            )
                            Text(
                                "Admin access is granted only by a verified server-side role assignment.",
                                color = TextMuted,
                                fontSize = 12.sp
                            )
                            OutlinedButton(
                                onClick = onSignOut,
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !isAuthBusy
                            ) {
                                Text("Sign out")
                            }
                        } else {
                            if (!isAuthConfigured) {
                                Text(
                                    "No auth backend is configured. Set SUPABASE_URL/SUPABASE_ANON_KEY (recommended) or configure Firebase Auth to enable real sign-in.",
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 12.sp
                                )
                            }

                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Email") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PrimaryGold,
                                    unfocusedBorderColor = TextMuted,
                                    focusedTextColor = TextWhite,
                                    unfocusedTextColor = TextWhite,
                                    focusedLabelColor = PrimaryGold,
                                    unfocusedLabelColor = TextMuted
                                )
                            )
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Password") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PrimaryGold,
                                    unfocusedBorderColor = TextMuted,
                                    focusedTextColor = TextWhite,
                                    unfocusedTextColor = TextWhite,
                                    focusedLabelColor = PrimaryGold,
                                    unfocusedLabelColor = TextMuted
                                )
                            )

                            Button(
                                onClick = {
                                    if (isSignUpMode) onSignUp(email, password) else onSignIn(email, password)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !isAuthBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGold),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                if (isAuthBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = SurfaceNavy
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(
                                    if (isSignUpMode) "Create account" else "Sign in",
                                    color = SurfaceNavy,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            TextButton(
                                onClick = { isSignUpMode = !isSignUpMode },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    if (isSignUpMode) "Already have an account? Sign in"
                                    else "Need an account? Create one",
                                    color = PrimaryGold
                                )
                            }
                        }

                        if (!authStatus.isNullOrBlank()) {
                            Text(authStatus, color = TextMuted, fontSize = 12.sp)
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SurfaceNavy),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Platform Tools", color = PrimaryGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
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
                        if (session.role.canAccessAdminCms) {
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
                        } else {
                            Text(
                                text = "Admin tools are available only to authorized administrator accounts.",
                                color = TextMuted,
                                fontSize = 12.sp
                            )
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
