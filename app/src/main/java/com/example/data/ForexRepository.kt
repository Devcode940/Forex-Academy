package com.example.data

object ForexRepository {

    val sampleCourses = listOf(
        Course(
            id = "c1",
            title = "Forex Masterclass: From Beginner to Pro",
            description = "Comprehensive masterclass covering currency pairs, market structure, liquidity sweeps, and advanced price action.",
            level = "Beginner to Advanced",
            category = "Core Curriculum",
            modulesCount = 10,
            durationHours = 24,
            progress = 0.35f,
            isEnrolled = true
        ),
        Course(
            id = "c2",
            title = "Institutional Liquidity & Order Blocks",
            description = "Learn how smart money moves the markets, identifying institutional order blocks and liquidity pools.",
            level = "Advanced",
            category = "Strategy",
            modulesCount = 6,
            durationHours = 12,
            progress = 0.0f,
            isEnrolled = false
        ),
        Course(
            id = "c3",
            title = "Advanced Risk Management & Trading Psychology",
            description = "Master position sizing, drawdown control, risk-to-reward ratios, and emotional discipline.",
            level = "Intermediate",
            category = "Psychology & Risk",
            modulesCount = 5,
            durationHours = 8,
            progress = 0.8f,
            isEnrolled = true
        )
    )

    val sampleModules = listOf(
        Module(
            id = "m1",
            courseId = "c1",
            title = "Module 1: Forex Fundamentals",
            orderIndex = 1,
            lessons = listOf(
                Lesson(
                    id = "l1",
                    moduleId = "m1",
                    title = "Understanding Currency Pairs & Major Currencies",
                    durationMinutes = 15,
                    videoUrl = "https://www.w3schools.com/html/mov_bbb.mp4",
                    contentText = "Foreign exchange (Forex) is the decentralized global market where all the world's currencies trade. Currencies are always traded in pairs, such as EUR/USD or GBP/JPY. The base currency is the first currency listed, and the quote currency is the second.",
                    pdfResourceName = "Forex_Fundamentals_Guide.pdf",
                    isCompleted = true,
                    learningObjectives = listOf("Define base and quote currencies", "Identify major currency pairs", "Understand pip and spread mechanics"),
                    keyTerminology = mapOf(
                        "Pip" to "Percentage in point; the smallest price move in forex.",
                        "Spread" to "The difference between the bid and ask price.",
                        "Lot" to "Standard unit size equal to 100,000 units of currency."
                    )
                ),
                Lesson(
                    id = "l2",
                    moduleId = "m1",
                    title = "Leverage, Margin & Lot Sizes",
                    durationMinutes = 20,
                    videoUrl = "https://www.w3schools.com/html/mov_bbb.mp4",
                    contentText = "Leverage allows traders to gain exposure to large market positions with a relatively small capital outlay. However, leverage acts as a double-edged sword, magnifying both profits and potential losses.",
                    pdfResourceName = "Leverage_and_Margin_Calculations.pdf",
                    isCompleted = true,
                    learningObjectives = listOf("Calculate margin requirements", "Understand leverage ratios (1:50, 1:500)", "Manage margin calls safely"),
                    keyTerminology = mapOf(
                        "Margin" to "The collateral required to open and maintain a leveraged position.",
                        "Leverage" to "Borrowed capital from a broker to increase potential return."
                    )
                )
            )
        ),
        Module(
            id = "m2",
            courseId = "c1",
            title = "Module 2: Candlestick Analysis",
            orderIndex = 2,
            lessons = listOf(
                Lesson(
                    id = "l3",
                    moduleId = "m2",
                    title = "Anatomy of Japanese Candlesticks",
                    durationMinutes = 18,
                    videoUrl = "https://www.w3schools.com/html/mov_bbb.mp4",
                    contentText = "Japanese candlesticks provide a visual representation of price action over a given timeframe. Each candle displays the Open, High, Low, and Close (OHLC). Green/White candles indicate bullish pressure, while Red/Black candles indicate bearish pressure.",
                    pdfResourceName = "Candlestick_Anatomy_Guide.pdf",
                    isCompleted = false,
                    learningObjectives = listOf("Identify OHLC components", "Distinguish bullish vs bearish candles", "Read wick rejections"),
                    keyTerminology = mapOf(
                        "Wick/Shadow" to "Lines indicating the high and low prices during the period.",
                        "Body" to "The range between the open and close price."
                    )
                ),
                Lesson(
                    id = "l4",
                    moduleId = "m2",
                    title = "Engulfing Patterns & Pin Bars",
                    durationMinutes = 25,
                    videoUrl = "https://www.w3schools.com/html/mov_bbb.mp4",
                    contentText = "Engulfing patterns and pin bars are high-probability reversal candlesticks. A bullish engulfing pattern occurs when a large green candle completely envelops the preceding smaller red candle at key support.",
                    pdfResourceName = "Reversal_Patterns_Handbook.pdf",
                    isCompleted = false,
                    learningObjectives = listOf("Recognize bullish and bearish engulfing formations", "Trade pin bar rejections at key zones"),
                    keyTerminology = mapOf(
                        "Engulfing" to "A dual-candle pattern where the second body completely engulfs the first.",
                        "Pin Bar" to "A single candle with a long wick showing price rejection."
                    )
                )
            )
        ),
        Module(
            id = "m3",
            courseId = "c1",
            title = "Module 3: Market Structure & Liquidity",
            orderIndex = 3,
            lessons = listOf(
                Lesson(
                    id = "l5",
                    moduleId = "m3",
                    title = "Market Structure: BOS & CHoCH",
                    durationMinutes = 30,
                    videoUrl = "https://www.w3schools.com/html/mov_bbb.mp4",
                    contentText = "Market structure is defined by Higher Highs (HH) and Higher Lows (HL) in an uptrend, and Lower Lows (LL) and Lower Highs (LH) in a downtrend. Break of Structure (BOS) indicates trend continuation, while Change of Character (CHoCH) signals potential reversal.",
                    pdfResourceName = "Market_Structure_Masterclass.pdf",
                    isCompleted = false,
                    learningObjectives = listOf("Map swing highs and lows", "Identify Break of Structure (BOS)", "Spot Change of Character (CHoCH)"),
                    keyTerminology = mapOf(
                        "BOS" to "Break of Structure confirming trend continuation.",
                        "CHoCH" to "Change of Character indicating early trend reversal."
                    )
                )
            )
        )
    )

    val sampleQuiz = listOf(
        QuizQuestion(
            id = "q1",
            question = "In the currency pair EUR/USD, which is the base currency?",
            options = listOf("USD", "EUR", "GBP", "CHF"),
            correctAnswerIndex = 1,
            explanation = "The first currency listed in a currency pair is always the base currency (EUR), while USD is the quote currency."
        ),
        QuizQuestion(
            id = "q2",
            question = "What does a Bullish Engulfing candlestick pattern indicate?",
            options = listOf("Continued downward trend", "Market consolidation", "Potential upward reversal from support", "High market spread"),
            correctAnswerIndex = 2,
            explanation = "A bullish engulfing pattern at a support level indicates buyers have overpowered sellers, signaling a potential bullish reversal."
        ),
        QuizQuestion(
            id = "q3",
            question = "What does CHoCH stand for in modern price action trading?",
            options = listOf("Chart of Candlestick History", "Change of Character", "Channel of Channels", "Cumulative High over Current High"),
            correctAnswerIndex = 1,
            explanation = "CHoCH stands for Change of Character, representing the first major break against the prevailing trend structure."
        )
    )

    val sampleMediaAssets = listOf(
        MediaAsset(
            id = "ma1",
            fileName = "Advanced_Order_Block_Strategy.mp4",
            fileType = "Video",
            fileSize = "142 MB",
            uploadDate = "2026-12-10",
            processingStatus = "Published",
            aiSummary = "Detailed breakdown of institutional order block identification and premium/discount pricing arrays."
        ),
        MediaAsset(
            id = "ma2",
            fileName = "Liquidity_Sweep_CheatSheet.pdf",
            fileType = "PDF",
            fileSize = "4.2 MB",
            uploadDate = "2026-12-09",
            processingStatus = "Approved",
            aiSummary = "Summary of buy-side and sell-side liquidity pools above equal highs and below equal lows."
        ),
        MediaAsset(
            id = "ma3",
            fileName = "Candlestick_Mastery_Diagrams.png",
            fileType = "Image",
            fileSize = "2.8 MB",
            uploadDate = "2026-12-08",
            processingStatus = "Processing",
            aiSummary = "Visual charts illustrating morning star, evening star, and hammer formations."
        )
    )

    val subscriptionPlans = listOf(
        SubscriptionPlan(
            id = "sub_monthly",
            name = "Monthly All-Access",
            price = "$29",
            interval = "per month",
            features = listOf(
                "Full access to all 10 core modules",
                "AI Forex Tutor unlimited RAG queries",
                "Live chart analysis & quiz centre",
                "Downloadable PDFs & trading guides"
            ),
            isPopular = false
        ),
        SubscriptionPlan(
            id = "sub_annual",
            name = "Annual VIP Membership",
            price = "$249",
            interval = "per year",
            features = listOf(
                "Save 30% compared to monthly",
                "All 10 Core Modules + Advanced Masterclasses",
                "Unlimited AI Tutor & custom lesson generator",
                "Priority VIP Discord & live webinar access"
            ),
            isPopular = true
        )
    )
}
