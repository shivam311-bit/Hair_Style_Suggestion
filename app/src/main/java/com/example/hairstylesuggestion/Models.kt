package com.example.hairstylesuggestion

enum class Gender { MALE, FEMALE }

enum class FaceShape {
    OVAL, ROUND, SQUARE, HEART, DIAMOND, OBLONG
}

data class HairStyle(
    val id: String,
    val name: String,
    val imageUrl: String,
    val gender: Gender,
    val suitableFaceShapes: List<FaceShape>
)

data class HairColor(
    val name: String,
    val hexCode: String,
    val description: String
)

data class User(
    val name: String,
    val contact: String, // Email or Mobile
    val ageRange: String
)
