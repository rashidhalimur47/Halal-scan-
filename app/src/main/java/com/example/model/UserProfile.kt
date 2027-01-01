package com.example.model

data class UserProfile(
    val avoidPeanuts: Boolean = false,
    val avoidGluten: Boolean = false,
    val avoidDairy: Boolean = false,
    val avoidSoy: Boolean = false,
    val avoidEggs: Boolean = false,
    val avoidFish: Boolean = false,
    val avoidShellfish: Boolean = false,
    val avoidTreeNuts: Boolean = false,
    val isVegan: Boolean = false,
    val isVegetarian: Boolean = false,
    val strictMashbuhAsHaram: Boolean = false,
    val vibrationOnScan: Boolean = true,
    val soundOnScan: Boolean = true,
    val offlinePriority: Boolean = false,
    val highContrastVerdict: Boolean = false,
    val fiqhSchool: String = "Hanafi",
    val isDarkMode: Boolean = true
) {
    fun getActiveAllergens(): List<String> {
        val list = mutableListOf<String>()
        if (avoidPeanuts) list.add("Peanuts")
        if (avoidGluten) list.add("Gluten / Wheat")
        if (avoidDairy) list.add("Dairy / Milk / Lactose")
        if (avoidSoy) list.add("Soy / Soya")
        if (avoidEggs) list.add("Eggs / Albumin")
        if (avoidFish) list.add("Fish")
        if (avoidShellfish) list.add("Shellfish / Crustaceans")
        if (avoidTreeNuts) list.add("Tree Nuts")
        return list
    }

    fun activePreferenceCount(): Int {
        var count = 0
        if (strictMashbuhAsHaram) count++
        if (isVegan) count++
        if (isVegetarian) count++
        count += getActiveAllergens().size
        return count
    }
}
