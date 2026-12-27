package com.example.data.local

data class CatalogFashionItem(
    val id: String,
    val name: String,
    val category: String,
    val color: String,
    val size: String,
    val season: String,
    val swatchHex: Long,
    val description: String
)

object FashionCatalog {
    val categories = listOf(
        "Shirts", "T-shirts", "Tops", "Pants", "Jeans", "Skirts",
        "Dresses", "Hijabs", "Scarves", "Shoes", "Bags", "Jewellery", "Accessories"
    )

    val occasions = listOf(
        "University", "Office", "Party", "Wedding", "Casual",
        "Travel", "Family event", "Festival", "Daily wear"
    )

    val seasons = listOf("All Season", "Spring", "Summer", "Autumn", "Winter")

    val items: List<CatalogFashionItem> = listOf(
        CatalogFashionItem("cat_1", "Blush Satin Collar Shirt", "Shirts", "Blush Pink", "M", "All Season", 0xFFF7C5D8, "Soft tailored satin button-down for office or university."),
        CatalogFashionItem("cat_2", "Ivory Linen Breeze Shirt", "Shirts", "Ivory", "S", "Summer", 0xFFF9F1E4, "Breathable cotton-linen blend with pearl buttons."),
        CatalogFashionItem("cat_3", "Lavender Oversized Tee", "T-shirts", "Lavender", "M", "Summer", 0xFFD9C3F7, "Relaxed combed cotton crewneck tee."),
        CatalogFashionItem("cat_4", "Pearl White Essential Tee", "T-shirts", "Pearl White", "S", "All Season", 0xFFF5F3F7, "Everyday soft jersey basic."),
        CatalogFashionItem("cat_5", "Rose Petal Ruffle Top", "Tops", "Rose", "M", "Spring", 0xFFF29BB6, "Flowy chiffon peplum top with delicate cuffs."),
        CatalogFashionItem("cat_6", "Mint Pleated Tunic Top", "Tops", "Mint", "L", "Summer", 0xFFB8E6D1, "Modest longline pleated tunic."),
        CatalogFashionItem("cat_7", "Champagne Wide-Leg Trousers", "Pants", "Champagne", "M", "All Season", 0xFFEADBC0, "High-waisted tailored wide-leg pants."),
        CatalogFashionItem("cat_8", "Charcoal Office Slacks", "Pants", "Charcoal", "M", "All Season", 0xFF5A5662, "Structured ankle-length work trousers."),
        CatalogFashionItem("cat_9", "Powder Blue Mom Jeans", "Jeans", "Powder Blue", "28", "All Season", 0xFFA4CBE8, "Classic relaxed straight denim."),
        CatalogFashionItem("cat_10", "Indigo High-Rise Denim", "Jeans", "Indigo", "29", "Winter", 0xFF4B6587, "Full-length dark wash stretch jeans."),
        CatalogFashionItem("cat_11", "Lilac Pleated Midi Skirt", "Skirts", "Lilac", "M", "Spring", 0xFFCDB4F6, "Swirling sunray pleated midi skirt."),
        CatalogFashionItem("cat_12", "Cream Floral A-Line Skirt", "Skirts", "Cream", "S", "Summer", 0xFFF5E5C6, "Breezy ankle-grazing A-line silhouette."),
        CatalogFashionItem("cat_13", "Orchid Evening Gown", "Dresses", "Orchid", "M", "Party", 0xFFE582AF, "Graceful draped maxi dress for weddings & parties."),
        CatalogFashionItem("cat_14", "Sage Cottage Midi Dress", "Dresses", "Sage", "S", "Spring", 0xFFA3D4BC, "Smocked bodice with tiered midi skirt."),
        CatalogFashionItem("cat_15", "Dusty Rose Chiffon Hijab", "Hijabs", "Dusty Rose", "Free", "All Season", 0xFFE4A5BA, "Lightweight georgette-chiffon wrap."),
        CatalogFashionItem("cat_16", "Pearl Silk-Modal Hijab", "Hijabs", "Pearl", "Free", "All Season", 0xFFF3ECE8, "Breathable everyday modal hijab with satin sheen."),
        CatalogFashionItem("cat_17", "Blossom Printed Silk Scarf", "Scarves", "Blush", "Free", "Spring", 0xFFF6BCD0, "Square floral accent scarf for neck or bag."),
        CatalogFashionItem("cat_18", "Nude Block-Heel Sandals", "Shoes", "Nude", "38", "All Season", 0xFFE3C2AF, "Cushioned low block heel for all-day comfort."),
        CatalogFashionItem("cat_19", "Cloud White Sneakers", "Shoes", "White", "38", "All Season", 0xFFF0F2F5, "Minimalist platform sneakers for campus & travel."),
        CatalogFashionItem("cat_20", "Quilted Mauve Crossbody Bag", "Bags", "Mauve", "Medium", "All Season", 0xFFD99BB6, "Gold-chain quilted shoulder/crossbody bag."),
        CatalogFashionItem("cat_21", "Cream Structured Tote", "Bags", "Cream", "Large", "All Season", 0xFFF0DEC2, "Fits laptop, notebook, and daily essentials."),
        CatalogFashionItem("cat_22", "Freshwater Pearl Drop Earrings", "Jewellery", "Pearl Gold", "Free", "All Season", 0xFFF2D694, "Dainty gold-plated pearl drops."),
        CatalogFashionItem("cat_23", "Butterfly Pendant Necklace", "Jewellery", "Rose Gold", "Free", "All Season", 0xFFEAB3A0, "Fine chain with delicate butterfly charm."),
        CatalogFashionItem("cat_24", "Satin Ribbon Hair Claw", "Accessories", "Blush", "Free", "All Season", 0xFFF4B6C2, "Matte pearl claw clip with detachable ribbon.")
    )
}
