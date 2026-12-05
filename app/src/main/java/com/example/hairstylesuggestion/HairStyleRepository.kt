package com.example.hairstylesuggestion

object HairStyleRepository {
    private const val PACKAGE_NAME = "com.example.hairstylesuggestion"

    fun getMaleStyles(): List<HairStyle> {
        return List(51) { i ->
            val index = i + 1
            HairStyle(
                id = "m_$index",
                name = "Men's Hairstyle #$index",
                // Points to m_1, m_2... m_51 in drawable
                imageUrl = "android.resource://$PACKAGE_NAME/drawable/m_$index",
                gender = Gender.MALE,
                suitableFaceShapes = listOf(FaceShape.values()[i % FaceShape.values().size])
            )
        }
    }

    fun getFemaleStyles(): List<HairStyle> {
        return List(51) { i ->
            val index = i + 1
            HairStyle(
                id = "f_$index",
                name = "Women's Hairstyle #$index",
                // Points to f_1, f_2... f_51 in drawable
                imageUrl = "android.resource://$PACKAGE_NAME/drawable/f_$index",
                gender = Gender.FEMALE,
                suitableFaceShapes = listOf(FaceShape.values()[i % FaceShape.values().size])
            )
        }
    }

    private val colors = listOf(
        HairColor("Natural Black", "#000000", "Classic and versatile."),
        HairColor("Dark Brown", "#3D2314", "Warm and professional."),
        HairColor("Ash Blonde", "#B5A68B", "Trendy and cool-toned."),
        HairColor("Copper Red", "#A52A2A", "Bold and vibrant."),
        HairColor("Platinum Blonde", "#E5E4E2", "Edgy and modern."),
        HairColor("Honey Brown", "#A67B5B", "Soft and sunny.")
    )

    fun getBestSuggestion(gender: Gender, faceShape: FaceShape): HairStyle? {
        val styles = if (gender == Gender.MALE) getMaleStyles() else getFemaleStyles()
        return styles
            .filter { it.suitableFaceShapes.contains(faceShape) }
            .shuffled()
            .firstOrNull()
    }

    fun getColorSuggestions(): List<HairColor> {
        return colors
    }
}
