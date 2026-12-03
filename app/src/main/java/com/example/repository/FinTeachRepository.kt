package com.example.repository

import com.example.model.Lesson
import com.example.model.QuizQuestion

class FinTeachRepository {

    fun getLessons(): List<Lesson> = listOf(
        Lesson(
            id = "lesson_budgeting",
            title = "The 50 / 30 / 20 Budget Rule",
            category = "Budgeting",
            readMinutes = 2,
            summary = "A simple framework to divide every paycheck before you spend it so saving happens automatically.",
            keyPoints = listOf(
                "50% Needs: Rent, groceries, utilities, transit, and minimum loan payments.",
                "30% Wants: Dining out, streaming, travel, and lifestyle upgrades.",
                "20% Savings & Debt: Emergency cushion, investments, and extra debt payoff."
            ),
            actionableTip = "Pay yourself first: move your 20% savings right on payday before discretionary spending begins."
        ),
        Lesson(
            id = "lesson_upi",
            title = "How UPI & Instant Rails Work",
            category = "UPI & Payments",
            readMinutes = 3,
            summary = "Understand Virtual Payment Addresses (VPAs), atomic settlement, and why your PIN is strictly for outgoing debits.",
            keyPoints = listOf(
                "UPI maps a human-readable ID (like name@bank) to your bank account without exposing account numbers.",
                "Transfers settle atomically: either both debit and credit succeed, or neither changes your balance.",
                "You NEVER need to enter your PIN or scan a QR code to receive money."
            ),
            actionableTip = "Always verify the recipient's registered name on the confirmation screen before typing your PIN."
        ),
        Lesson(
            id = "lesson_saving",
            title = "Emergency Funds & Compounding",
            category = "Saving",
            readMinutes = 3,
            summary = "Why a liquid buffer protects your long-term investments from unexpected shocks.",
            keyPoints = listOf(
                "Target 3 to 6 months of essential expenses in a separate, easy-to-access account.",
                "Without an emergency fund, a single surprise bill forces high-interest borrowing.",
                "Consistent monthly deposits grow exponentially when returns compound over years."
            ),
            actionableTip = "Start small: automating even ₹500 per week builds ₹26,000 in one year."
        ),
        Lesson(
            id = "lesson_security",
            title = "Digital Wallet Scam Shield",
            category = "Security",
            readMinutes = 2,
            summary = "Recognize social engineering tricks used against digital wallet and UPI users.",
            keyPoints = listOf(
                "Collect requests ask you to pay; never approve a collect prompt expecting a refund.",
                "Keep app lock, biometric authentication, and unique 4–6 digit PINs enabled.",
                "Never share OTPs, screen-sharing access, or PINs with anyone claiming to be support."
            ),
            actionableTip = "After 3 failed PIN attempts, a temporary cooldown protects your wallet from guessing attacks."
        )
    )

    fun getQuizQuestions(): List<QuizQuestion> = listOf(
        QuizQuestion(
            id = "q1",
            topic = "Budgeting",
            question = "In the 50/30/20 budgeting rule, what does the 20% slice represent?",
            options = listOf(
                "Dining out and entertainment",
                "Savings, emergency fund, and investments",
                "Monthly rent and electricity bills",
                "Impulse online shopping"
            ),
            correctIndex = 1,
            explanation = "50% covers essential needs, 30% covers wants, and 20% builds savings, emergency reserves, and investments."
        ),
        QuizQuestion(
            id = "q2",
            topic = "UPI & Payments",
            question = "Someone sends you a QR code or collect link claiming you need to enter your PIN to receive a refund. What should you do?",
            options = listOf(
                "Enter your PIN quickly so the refund doesn't expire",
                "Decline immediately — a PIN is only required to send money",
                "Send ₹1 first to verify their account",
                "Share your OTP over chat"
            ),
            correctIndex = 1,
            explanation = "Receiving money never requires entering your PIN or approving a collect request. Approving it debits your wallet."
        ),
        QuizQuestion(
            id = "q3",
            topic = "Saving",
            question = "How many months of essential living expenses is a healthy target for an emergency fund?",
            options = listOf(
                "1 week",
                "3 to 6 months",
                "24 months in locked real estate",
                "None if you have a credit card"
            ),
            correctIndex = 1,
            explanation = "3 to 6 months of essential expenses in liquid savings cushions medical bills or job transitions without high-interest debt."
        ),
        QuizQuestion(
            id = "q4",
            topic = "UPI & Payments",
            question = "What makes an atomic wallet transfer safe if the process fails halfway?",
            options = listOf(
                "Both sender debit and receiver credit roll back together",
                "The sender is debited and receives a voucher later",
                "The receiver gets paid twice",
                "The app deletes the user's history"
            ),
            correctIndex = 0,
            explanation = "Atomic database transactions ensure all steps succeed together or roll back completely so money is never lost in transit."
        ),
        QuizQuestion(
            id = "q5",
            topic = "Security",
            question = "Why should PINs be stored as cryptographic hashes instead of plain text?",
            options = listOf(
                "To make the PIN shorter to type",
                "So even if storage is inspected, the original PIN cannot be read",
                "To increase battery life",
                "So the app can email your PIN back to you"
            ),
            correctIndex = 1,
            explanation = "Salted SHA-256 hashing is one-way: the app verifies your PIN by hashing your input and comparing digests."
        ),
        QuizQuestion(
            id = "q6",
            topic = "Budgeting",
            question = "What is the most effective habit to hit your monthly savings target?",
            options = listOf(
                "Save whatever happens to be left at month-end",
                "Move your savings on payday before spending on wants",
                "Keep all money in cash at home",
                "Skip tracking small daily purchases"
            ),
            correctIndex = 1,
            explanation = "Paying yourself first locks in your savings goal before everyday discretionary spending erodes it."
        )
    )
}
