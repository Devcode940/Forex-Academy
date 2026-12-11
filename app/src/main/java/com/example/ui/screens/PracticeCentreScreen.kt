package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.QuizQuestion
import com.example.ui.theme.CardNavy
import com.example.ui.theme.PrimaryGold
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeCentreScreen(
    questions: List<QuizQuestion>
) {
    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var score by remember { mutableIntStateOf(0) }
    var quizCompleted by remember { mutableStateOf(false) }

    val currentQ = if (questions.isNotEmpty()) questions[currentIndex] else null

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Quiz, contentDescription = "Quiz", tint = PrimaryGold)
                        Text("Practice Centre & Quizzes", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceNavy)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (quizCompleted) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CardNavy),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Quiz Completed!", color = PrimaryGold, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Your Score: $score / ${questions.size}", color = TextWhite, fontSize = 18.sp)
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = {
                                currentIndex = 0
                                score = 0
                                selectedOption = null
                                quizCompleted = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGold)
                        ) {
                            Text("Retake Quiz", color = SurfaceNavy, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else if (currentQ != null) {
                // Progress counter
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Question ${currentIndex + 1} of ${questions.size}", color = TextMuted, fontSize = 12.sp)
                    Text("Score: $score", color = PrimaryGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CardNavy),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = currentQ.question,
                            color = TextWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            lineHeight = 22.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        currentQ.options.forEachIndexed { idx, option ->
                            val isSelected = selectedOption == idx
                            val isCorrect = idx == currentQ.correctAnswerIndex
                            val buttonColor = when {
                                selectedOption == null -> SurfaceNavy
                                isCorrect -> MaterialTheme.colorScheme.secondary
                                isSelected -> MaterialTheme.colorScheme.error
                                else -> SurfaceNavy
                            }

                            Button(
                                onClick = {
                                    if (selectedOption == null) {
                                        selectedOption = idx
                                        if (isCorrect) score++
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = buttonColor),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = option,
                                    color = TextWhite,
                                    modifier = Modifier.fillMaxWidth(),
                                    fontSize = 14.sp
                                )
                            }
                        }

                        if (selectedOption != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Explanation: ${currentQ.explanation}",
                                color = PrimaryGold,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    selectedOption = null
                                    if (currentIndex < questions.size - 1) {
                                        currentIndex++
                                    } else {
                                        quizCompleted = true
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGold)
                            ) {
                                Text(
                                    text = if (currentIndex < questions.size - 1) "Next Question" else "View Results",
                                    color = SurfaceNavy,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
