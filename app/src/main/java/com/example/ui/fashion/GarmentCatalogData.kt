package com.example.ui.fashion

import com.example.data.local.FashionItemEntity
import com.example.data.local.GarmentSlotSelection
import kotlinx.serialization.Serializable

enum class OutfitSlot(val id: String, val label: String) {
    UPPER("UPPER", "Upper Part"),
    LOWER("LOWER", "Lower Part"),
    SHOES("SHOES", "Shoes & Footwear"),
    ACCESSORY("ACCESSORY", "Bag & Accessories")
}

enum class GarmentSilhouette {
    CLASSIC_SHIRT,
    RELAXED_SHIRT,
    BLOUSE_PUFF,
    BLOUSE_WRAP,
    TSHIRT,
    TOP_PEPLUM,
    TOP_TUNIC,
    TOP_CROP,
    PANTS_STRAIGHT,
    TROUSERS_WIDE,
    TROUSERS_PLEATED,
    JEANS_MOM,
    JEANS_FLARE,
    SKIRT_ALINE,
    SKIRT_PLEATED,
    SKIRT_PENCIL,
    SKIRT_TIERED,
    DRESS_ALINE,
    DRESS_MAXI,
    DRESS_WRAP,
    DRESS_TIERED,
    THREE_PIECE_KAMEEZ,
    THREE_PIECE_SUIT,
    JACKET_BLAZER,
    JACKET_DENIM,
    JACKET_TRENCH,
    JACKET_CROPPED,
    CARDIGAN_OPEN,
    CARDIGAN_BELTED,
    SWEATER_CREW,
    SWEATER_TURTLENECK,
    TRADITIONAL_SAREE,
    TRADITIONAL_ANARKALI,
    TRADITIONAL_KURTI,
    SHOE_HEEL,
    SHOE_SNEAKER,
    SHOE_LOAFER,
    SHOE_BOOT,
    SHOE_SANDAL,
    SHOE_FLAT,
    HIJAB_DRAPE,
    SCARF_NECK,
    BAG_TOTE,
    BAG_CROSSBODY,
    JEWELLERY_NECKLACE
}

enum class NecklineStyle {
    POINTED_COLLAR, MANDARIN_COLLAR, PETER_PAN_COLLAR, ROUND, V_NECK,
    BOAT, SQUARE, SWEETHEART, BOW_TIE, TURTLENECK, WRAP_V, SHIRT_LAPEL, NONE
}

enum class SleeveStyle {
    LONG_CUFF, SHORT, CAP, PUFF_SHORT, PUFF_LONG, THREE_QUARTER,
    BELL, SLEEVELESS, BALLOON, KIMONO, NONE
}

enum class HemStyle {
    STRAIGHT, CURVED, PEPLUM_FLARE, TIED_WAIST, BELTED, CROPPED,
    MIDI_FLARE, MAXI_SWEEP, RIBBED_TRIM, CUFFED, RAW_EDGE
}

enum class PatternStyle {
    SOLID, VERTICAL_STRIPES, HORIZONTAL_STRIPES, GINGHAM_PLAID,
    POLKA_DOTS, FLORAL_BOTANICAL, RIBBED_KNIT, COLOR_BLOCK, EMBROIDERY_TRIM
}

enum class DetailStyle {
    BUTTON_PLACKET, PEARL_BUTTONS, CHEST_POCKETS, DOUBLE_BREASTED,
    ZIPPER_FRONT, BELT_SASH, LACE_UP, BUCKLE_STRAP, BOW_ACCENT,
    PLEAT_FOLDS, DENIM_STITCH, RUFFLE_TRIM, CLEAN_MINIMAL
}

@Serializable
data class GarmentDesign(
    val id: String,
    val name: String,
    val category: String,
    val slot: OutfitSlot,
    val silhouette: GarmentSilhouette,
    val neckline: NecklineStyle,
    val sleeveStyle: SleeveStyle,
    val hemStyle: HemStyle,
    val pattern: PatternStyle,
    val detailStyle: DetailStyle,
    val defaultColorHex: Long,
    val trimColorHex: Long,
    val defaultColorName: String,
    val season: String,
    val description: String
) {
    fun toSlotSelection(overrideColorHex: Long? = null): GarmentSlotSelection = GarmentSlotSelection(
        slot = slot.id,
        catalogDesignId = id,
        wardrobeItemId = null,
        name = name,
        category = category,
        silhouette = silhouette.name,
        neckline = neckline.name,
        sleeveStyle = sleeveStyle.name,
        hemStyle = hemStyle.name,
        pattern = pattern.name,
        detailStyle = detailStyle.name,
        imageUri = "",
        customColorHex = overrideColorHex ?: defaultColorHex,
        originalColorHex = defaultColorHex,
        trimColorHex = trimColorHex
    )
}

object GarmentCatalogRepository {

    val allCategories: List<String> = listOf(
        "Shirts",
        "Blouses",
        "T-Shirts",
        "Tops",
        "Pants",
        "Trousers",
        "Jeans",
        "Skirts",
        "Dresses",
        "Three-Piece Outfits",
        "Jackets",
        "Cardigans",
        "Sweaters",
        "Traditional Clothing",
        "Shoes",
        "Hijabs & Scarves",
        "Bags & Accessories"
    )

    fun slotForCategory(category: String): OutfitSlot = when (category) {
        "Shirts", "Blouses", "T-Shirts", "T-shirts", "Tops",
        "Dresses", "Three-Piece Outfits", "Traditional Clothing",
        "Jackets", "Cardigans", "Sweaters" -> OutfitSlot.UPPER
        "Pants", "Trousers", "Jeans", "Skirts" -> OutfitSlot.LOWER
        "Shoes" -> OutfitSlot.SHOES
        else -> OutfitSlot.ACCESSORY
    }

    fun categoriesForSlot(slot: OutfitSlot): List<String> = when (slot) {
        OutfitSlot.UPPER -> listOf(
            "Shirts", "Blouses", "T-Shirts", "Tops",
            "Jackets", "Cardigans", "Sweaters",
            "Dresses", "Three-Piece Outfits", "Traditional Clothing"
        )
        OutfitSlot.LOWER -> listOf("Pants", "Trousers", "Jeans", "Skirts")
        OutfitSlot.SHOES -> listOf("Shoes")
        OutfitSlot.ACCESSORY -> listOf("Bags & Accessories", "Hijabs & Scarves")
    }

    val allDesigns: List<GarmentDesign> by lazy { buildFullCatalog() }

    fun findById(id: String): GarmentDesign? = allDesigns.find { it.id == id }

    fun designsForCategory(category: String): List<GarmentDesign> =
        if (category == "ALL") allDesigns else allDesigns.filter { it.category.equals(category, ignoreCase = true) }

    fun fromWardrobeItem(item: FashionItemEntity): GarmentSlotSelection {
        val slot = slotForCategory(item.category)
        val fallbackDesign = designsForCategory(
            when (item.category) {
                "T-shirts" -> "T-Shirts"
                "Hijabs", "Scarves" -> "Hijabs & Scarves"
                "Bags", "Jewellery", "Accessories" -> "Bags & Accessories"
                else -> item.category
            }
        ).firstOrNull()
        return GarmentSlotSelection(
            slot = slot.id,
            catalogDesignId = fallbackDesign?.id ?: "",
            wardrobeItemId = item.id,
            name = item.name,
            category = item.category,
            silhouette = (fallbackDesign?.silhouette ?: GarmentSilhouette.CLASSIC_SHIRT).name,
            neckline = (fallbackDesign?.neckline ?: NecklineStyle.ROUND).name,
            sleeveStyle = (fallbackDesign?.sleeveStyle ?: SleeveStyle.SHORT).name,
            hemStyle = (fallbackDesign?.hemStyle ?: HemStyle.STRAIGHT).name,
            pattern = (fallbackDesign?.pattern ?: PatternStyle.SOLID).name,
            detailStyle = (fallbackDesign?.detailStyle ?: DetailStyle.CLEAN_MINIMAL).name,
            imageUri = item.imageUri,
            customColorHex = item.swatchHex,
            originalColorHex = item.swatchHex,
            trimColorHex = 0xFF3E1F2E
        )
    }

    private data class VariationSpec(
        val title: String,
        val sil: GarmentSilhouette,
        val neck: NecklineStyle,
        val sleeve: SleeveStyle,
        val hem: HemStyle,
        val pat: PatternStyle,
        val det: DetailStyle,
        val colorHex: Long,
        val colorName: String,
        val trimHex: Long = 0xFF3E1F2E,
        val season: String = "All Season",
        val desc: String
    )

    private fun mapVariations(
        prefix: String,
        category: String,
        slot: OutfitSlot,
        specs: List<VariationSpec>
    ): List<GarmentDesign> = specs.mapIndexed { idx, v ->
        GarmentDesign(
            id = "${prefix}_${idx + 1}",
            name = v.title,
            category = category,
            slot = slot,
            silhouette = v.sil,
            neckline = v.neck,
            sleeveStyle = v.sleeve,
            hemStyle = v.hem,
            pattern = v.pat,
            detailStyle = v.det,
            defaultColorHex = v.colorHex,
            trimColorHex = v.trimHex,
            defaultColorName = v.colorName,
            season = v.season,
            description = v.desc
        )
    }

    private fun buildFullCatalog(): List<GarmentDesign> {
        val shirts = mapVariations(
            "shirt", "Shirts", OutfitSlot.UPPER,
            listOf(
                VariationSpec("Classic Oxford Button-Down", GarmentSilhouette.CLASSIC_SHIRT, NecklineStyle.POINTED_COLLAR, SleeveStyle.LONG_CUFF, HemStyle.CURVED, PatternStyle.SOLID, DetailStyle.BUTTON_PLACKET, 0xFFF7C5D8, "Blush Pink", desc = "Tailored pointed-collar shirt with full button placket."),
                VariationSpec("Crisp Poplin Office Shirt", GarmentSilhouette.CLASSIC_SHIRT, NecklineStyle.POINTED_COLLAR, SleeveStyle.LONG_CUFF, HemStyle.STRAIGHT, PatternStyle.VERTICAL_STRIPES, DetailStyle.CHEST_POCKETS, 0xFFC7E2F6, "Sky Blue", desc = "Vertical pinstripe poplin with structured pocket."),
                VariationSpec("Mandarin Collar Linen Shirt", GarmentSilhouette.RELAXED_SHIRT, NecklineStyle.MANDARIN_COLLAR, SleeveStyle.THREE_QUARTER, HemStyle.CURVED, PatternStyle.SOLID, DetailStyle.PEARL_BUTTONS, 0xFFF9F1E4, "Ivory", desc = "Breathable mandarin-neck linen shirt with rolled cuffs."),
                VariationSpec("Peter Pan Scallop Shirt", GarmentSilhouette.CLASSIC_SHIRT, NecklineStyle.PETER_PAN_COLLAR, SleeveStyle.SHORT, HemStyle.STRAIGHT, PatternStyle.POLKA_DOTS, DetailStyle.PEARL_BUTTONS, 0xFFE9D8FC, "Lilac", desc = "Rounded collar button shirt with playful polka accents."),
                VariationSpec("Relaxed Oversized Boyfriend Shirt", GarmentSilhouette.RELAXED_SHIRT, NecklineStyle.POINTED_COLLAR, SleeveStyle.LONG_CUFF, HemStyle.CURVED, PatternStyle.SOLID, DetailStyle.CHEST_POCKETS, 0xFFBBEAD6, "Mint", desc = "Easy drape silhouette with twin utility chest pockets."),
                VariationSpec("Tie-Front Cropped Resort Shirt", GarmentSilhouette.TOP_CROP, NecklineStyle.POINTED_COLLAR, SleeveStyle.SHORT, HemStyle.TIED_WAIST, PatternStyle.GINGHAM_PLAID, DetailStyle.BOW_ACCENT, 0xFFFCD6BA, "Apricot", desc = "Waist-knotted gingham shirt for warm sunny days."),
                VariationSpec("Ruffle Placket Heritage Shirt", GarmentSilhouette.CLASSIC_SHIRT, NecklineStyle.MANDARIN_COLLAR, SleeveStyle.PUFF_LONG, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.RUFFLE_TRIM, 0xFFF5E6EE, "Rose Milk", desc = "Soft pleated front ruffle trim with puff cuffs."),
                VariationSpec("Chambray Utility Pocket Shirt", GarmentSilhouette.RELAXED_SHIRT, NecklineStyle.POINTED_COLLAR, SleeveStyle.LONG_CUFF, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.DENIM_STITCH, 0xFF8AAED0, "Chambray Blue", desc = "Contrast stitched denim-feel casual shirt."),
                VariationSpec("Satin French-Cuff Evening Shirt", GarmentSilhouette.CLASSIC_SHIRT, NecklineStyle.V_NECK, SleeveStyle.LONG_CUFF, HemStyle.CURVED, PatternStyle.SOLID, DetailStyle.PEARL_BUTTONS, 0xFFD99BB6, "Mauve Silk", desc = "Smooth V-placket evening shirt with luminous buttons."),
                VariationSpec("Short-Sleeve Cuban Camp Shirt", GarmentSilhouette.RELAXED_SHIRT, NecklineStyle.SHIRT_LAPEL, SleeveStyle.SHORT, HemStyle.STRAIGHT, PatternStyle.FLORAL_BOTANICAL, DetailStyle.BUTTON_PLACKET, 0xFFAEE0CE, "Seafoam", desc = "Open camp lapel collar with botanical motif."),
                VariationSpec("Belted Safari Tunic Shirt", GarmentSilhouette.TOP_TUNIC, NecklineStyle.POINTED_COLLAR, SleeveStyle.THREE_QUARTER, HemStyle.BELTED, PatternStyle.SOLID, DetailStyle.CHEST_POCKETS, 0xFFE4CFA9, "Sandstone", desc = "Longline waist-belted shirt with double flap pockets."),
                VariationSpec("Color-Block Collegiate Shirt", GarmentSilhouette.CLASSIC_SHIRT, NecklineStyle.POINTED_COLLAR, SleeveStyle.LONG_CUFF, HemStyle.STRAIGHT, PatternStyle.COLOR_BLOCK, DetailStyle.BUTTON_PLACKET, 0xFFF4B6C2, "Rose & Cream", desc = "Crisp contrast collar & cuff panelled shirt."),
                VariationSpec("Puff-Sleeve Poplin Shirt", GarmentSilhouette.BLOUSE_PUFF, NecklineStyle.PETER_PAN_COLLAR, SleeveStyle.PUFF_SHORT, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.BUTTON_PLACKET, 0xFFFFFFFF, "Snow White", desc = "Romantic structured puff sleeves on crisp cotton."),
                VariationSpec("Embroidered Yoke Cotton Shirt", GarmentSilhouette.CLASSIC_SHIRT, NecklineStyle.MANDARIN_COLLAR, SleeveStyle.LONG_CUFF, HemStyle.CURVED, PatternStyle.EMBROIDERY_TRIM, DetailStyle.PEARL_BUTTONS, 0xFFFCE2EC, "Soft Petal", desc = "Artisanal floral yoke embroidery with pearl closures."),
                VariationSpec("Boxy Pocket Minimal Shirt", GarmentSilhouette.RELAXED_SHIRT, NecklineStyle.POINTED_COLLAR, SleeveStyle.CAP, HemStyle.CROPPED, PatternStyle.SOLID, DetailStyle.CHEST_POCKETS, 0xFFCFD8DC, "Mist Grey", desc = "Clean cropped boxy cut with sharp cap sleeves."),
                VariationSpec("Checked Flannel Cozy Shirt", GarmentSilhouette.RELAXED_SHIRT, NecklineStyle.POINTED_COLLAR, SleeveStyle.LONG_CUFF, HemStyle.CURVED, PatternStyle.GINGHAM_PLAID, DetailStyle.CHEST_POCKETS, 0xFFD47B8E, "Berry Check", season = "Winter", desc = "Soft brushed check shirt for cool breezes."),
                VariationSpec("Pleated Bib Tuxedo Shirt", GarmentSilhouette.CLASSIC_SHIRT, NecklineStyle.MANDARIN_COLLAR, SleeveStyle.LONG_CUFF, HemStyle.STRAIGHT, PatternStyle.VERTICAL_STRIPES, DetailStyle.PLEAT_FOLDS, 0xFFF6EFE6, "Pearl Cream", desc = "Crisp vertical bib pleats for formal styling."),
                VariationSpec("Kimono Sleeve Wrap Shirt", GarmentSilhouette.BLOUSE_WRAP, NecklineStyle.WRAP_V, SleeveStyle.KIMONO, HemStyle.TIED_WAIST, PatternStyle.SOLID, DetailStyle.BELT_SASH, 0xFFCDB4F6, "Orchid Mist", desc = "Flowing kimono-cut wrap shirt tied at waist."),
                VariationSpec("Sleeveless Structured Collar Shirt", GarmentSilhouette.CLASSIC_SHIRT, NecklineStyle.POINTED_COLLAR, SleeveStyle.SLEEVELESS, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.BUTTON_PLACKET, 0xFFFDF0B8, "Buttercream", desc = "Sleeveless crisp collared blouse for layering or summer."),
                VariationSpec("Bell-Cuff Romantic Shirt", GarmentSilhouette.CLASSIC_SHIRT, NecklineStyle.BOAT, SleeveStyle.BELL, HemStyle.CURVED, PatternStyle.FLORAL_BOTANICAL, DetailStyle.PEARL_BUTTONS, 0xFFE6A4B4, "Dusty Rose", desc = "Flared bell cuffs with delicate floral print.")
            )
        )

        val blouses = mapVariations(
            "blouse", "Blouses", OutfitSlot.UPPER,
            listOf(
                VariationSpec("Pussy-Bow Chiffon Blouse", GarmentSilhouette.BLOUSE_PUFF, NecklineStyle.BOW_TIE, SleeveStyle.LONG_CUFF, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.BOW_ACCENT, 0xFFF4B6C2, "Blush Rose", desc = "Signature neck-tie ribbon bow with sheer-feel sleeves."),
                VariationSpec("Victorian Lace-Trim Blouse", GarmentSilhouette.BLOUSE_PUFF, NecklineStyle.MANDARIN_COLLAR, SleeveStyle.PUFF_LONG, HemStyle.STRAIGHT, PatternStyle.EMBROIDERY_TRIM, DetailStyle.RUFFLE_TRIM, 0xFFFFF8F5, "Alabaster", desc = "High ruffled collar with delicate bodice lace trim."),
                VariationSpec("Sweetheart Milkmaid Blouse", GarmentSilhouette.BLOUSE_PUFF, NecklineStyle.SWEETHEART, SleeveStyle.PUFF_SHORT, HemStyle.CROPPED, PatternStyle.FLORAL_BOTANICAL, DetailStyle.RUFFLE_TRIM, 0xFFFAD2E1, "Petal Pink", desc = "Framed sweetheart bust with airy short puff sleeves."),
                VariationSpec("Surplice Satin Wrap Blouse", GarmentSilhouette.BLOUSE_WRAP, NecklineStyle.WRAP_V, SleeveStyle.THREE_QUARTER, HemStyle.TIED_WAIST, PatternStyle.SOLID, DetailStyle.BELT_SASH, 0xFFD9C3F7, "Wisteria", desc = "Draped cross-over bodice with side waist sash."),
                VariationSpec("Square-Neck Smocked Blouse", GarmentSilhouette.BLOUSE_PUFF, NecklineStyle.SQUARE, SleeveStyle.BALLOON, HemStyle.PEPLUM_FLARE, PatternStyle.GINGHAM_PLAID, DetailStyle.RUFFLE_TRIM, 0xFFB8E6D1, "Pastel Mint", desc = "Architectural square neckline with soft peplum flare."),
                VariationSpec("Flutter-Sleeve Polka Blouse", GarmentSilhouette.CLASSIC_SHIRT, NecklineStyle.V_NECK, SleeveStyle.CAP, HemStyle.CURVED, PatternStyle.POLKA_DOTS, DetailStyle.PEARL_BUTTONS, 0xFF425478, "Midnight Dot", desc = "Breezy flutter sleeves with classic dotted print."),
                VariationSpec("Pleated Neckline Silk Blouse", GarmentSilhouette.BLOUSE_WRAP, NecklineStyle.ROUND, SleeveStyle.SLEEVELESS, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.PLEAT_FOLDS, 0xFFEADBC0, "Champagne", desc = "Gathered keyhole collar for office & evening layering."),
                VariationSpec("Bishop-Sleeve Tie Blouse", GarmentSilhouette.BLOUSE_PUFF, NecklineStyle.V_NECK, SleeveStyle.BELL, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.BOW_ACCENT, 0xFFE898B5, "Flamingo", desc = "Voluminous draped sleeves cinched at the wrist."),
                VariationSpec("Peter Pan Contrast Trim Blouse", GarmentSilhouette.CLASSIC_SHIRT, NecklineStyle.PETER_PAN_COLLAR, SleeveStyle.SHORT, HemStyle.STRAIGHT, PatternStyle.COLOR_BLOCK, DetailStyle.BOW_ACCENT, 0xFFFBF7FA, "Porcelain", desc = "Sweet rounded collar outlined in dark contrast piping."),
                VariationSpec("Batwing Draped Kimono Blouse", GarmentSilhouette.BLOUSE_WRAP, NecklineStyle.BOAT, SleeveStyle.KIMONO, HemStyle.BELTED, PatternStyle.SOLID, DetailStyle.CLEAN_MINIMAL, 0xFF9AC5C1, "Eucalyptus", desc = "Effortless batwing silhouette with boat neckline."),
                VariationSpec("Embroidered Peasant Blouse", GarmentSilhouette.BLOUSE_PUFF, NecklineStyle.ROUND, SleeveStyle.THREE_QUARTER, HemStyle.STRAIGHT, PatternStyle.EMBROIDERY_TRIM, DetailStyle.BOW_ACCENT, 0xFFFDF3E7, "Warm Cream", desc = "Artisan botanical neckline trim with tassel ties."),
                VariationSpec("Asymmetric Fold Satin Blouse", GarmentSilhouette.BLOUSE_WRAP, NecklineStyle.BOAT, SleeveStyle.LONG_CUFF, HemStyle.CURVED, PatternStyle.SOLID, DetailStyle.PLEAT_FOLDS, 0xFFC59DD9, "Orchid", desc = "Sculptural draped neckline with clean cuffs."),
                VariationSpec("Vertical Stripe Tie-Cuff Blouse", GarmentSilhouette.CLASSIC_SHIRT, NecklineStyle.V_NECK, SleeveStyle.THREE_QUARTER, HemStyle.CURVED, PatternStyle.VERTICAL_STRIPES, DetailStyle.BOW_ACCENT, 0xFFA4CBE8, "Powder Stripe", desc = "Elongating stripes with bowed sleeve cuffs."),
                VariationSpec("Tiered Peplum Ruffle Blouse", GarmentSilhouette.TOP_PEPLUM, NecklineStyle.ROUND, SleeveStyle.PUFF_SHORT, HemStyle.PEPLUM_FLARE, PatternStyle.SOLID, DetailStyle.RUFFLE_TRIM, 0xFFF7B9C4, "Coral Blush", desc = "Double-flounce waist peplum for feminine shape."),
                VariationSpec("High-Neck Keyhole Pearl Blouse", GarmentSilhouette.CLASSIC_SHIRT, NecklineStyle.MANDARIN_COLLAR, SleeveStyle.LONG_CUFF, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.PEARL_BUTTONS, 0xFFEDE2F5, "Mist Violet", desc = "Refined standing collar with pearl cuff buttons."),
                VariationSpec("Floral Organza Balloon Blouse", GarmentSilhouette.BLOUSE_PUFF, NecklineStyle.SQUARE, SleeveStyle.BALLOON, HemStyle.STRAIGHT, PatternStyle.FLORAL_BOTANICAL, DetailStyle.CLEAN_MINIMAL, 0xFFF9D8E6, "Rose Organza", desc = "Romantic floral print with sculptural balloon sleeves."),
                VariationSpec("Cape-Sleeve Georgette Blouse", GarmentSilhouette.BLOUSE_WRAP, NecklineStyle.ROUND, SleeveStyle.CAP, HemStyle.CURVED, PatternStyle.SOLID, DetailStyle.RUFFLE_TRIM, 0xFF7FA3B8, "Slate Blue", desc = "Draped split cape sleeves for warm events."),
                VariationSpec("Fitted corset-seam Blouse", GarmentSilhouette.TOP_PEPLUM, NecklineStyle.SWEETHEART, SleeveStyle.LONG_CUFF, HemStyle.CROPPED, PatternStyle.SOLID, DetailStyle.BUTTON_PLACKET, 0xFF342A33, "Espresso Noir", desc = "Contoured princess seams with sculpted waist."),
                VariationSpec("Scalloped Hem Broderie Blouse", GarmentSilhouette.BLOUSE_PUFF, NecklineStyle.V_NECK, SleeveStyle.SHORT, HemStyle.CURVED, PatternStyle.EMBROIDERY_TRIM, DetailStyle.BUTTON_PLACKET, 0xFFF7F2EA, "Lace Ivory", desc = "Eyelet scalloped hemline with short flutter sleeves."),
                VariationSpec("Relaxed Pleated Back Blouse", GarmentSilhouette.RELAXED_SHIRT, NecklineStyle.BOAT, SleeveStyle.THREE_QUARTER, HemStyle.CURVED, PatternStyle.HORIZONTAL_STRIPES, DetailStyle.CLEAN_MINIMAL, 0xFFD9C2B0, "Latte", desc = "Breton-inspired horizontal stripes with boat neck.")
            )
        )

        val tshirts = mapVariations(
            "tshirt", "T-Shirts", OutfitSlot.UPPER,
            listOf(
                VariationSpec("Classic Crewneck Essential Tee", GarmentSilhouette.TSHIRT, NecklineStyle.ROUND, SleeveStyle.SHORT, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.CLEAN_MINIMAL, 0xFFF5F3F7, "Pearl White", desc = "Soft combed cotton everyday crewneck T-shirt."),
                VariationSpec("Lavender Oversized Boyfriend Tee", GarmentSilhouette.TSHIRT, NecklineStyle.ROUND, SleeveStyle.THREE_QUARTER, HemStyle.CURVED, PatternStyle.SOLID, DetailStyle.CHEST_POCKETS, 0xFFD9C3F7, "Lavender", desc = "Dropped-shoulder relaxed tee with chest pocket."),
                VariationSpec("Breton Striped Paris Tee", GarmentSilhouette.TSHIRT, NecklineStyle.BOAT, SleeveStyle.SHORT, HemStyle.STRAIGHT, PatternStyle.HORIZONTAL_STRIPES, DetailStyle.CLEAN_MINIMAL, 0xFFEBF2F7, "Navy Stripe", desc = "Timeless boat-neck horizontal stripe T-shirt."),
                VariationSpec("Baby-Ribbed Cropped Tee", GarmentSilhouette.TOP_CROP, NecklineStyle.ROUND, SleeveStyle.CAP, HemStyle.CROPPED, PatternStyle.RIBBED_KNIT, DetailStyle.CLEAN_MINIMAL, 0xFFF4B6C2, "Blush Pink", desc = "Snug ribbed knit cropped tee with neat cap sleeves."),
                VariationSpec("V-Neck Everyday Jersey Tee", GarmentSilhouette.TSHIRT, NecklineStyle.V_NECK, SleeveStyle.SHORT, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.CLEAN_MINIMAL, 0xFFB8E6D1, "Mint Breeze", desc = "Flattering V-neck stretch cotton tee."),
                VariationSpec("Ringer Contrast-Trim Tee", GarmentSilhouette.TSHIRT, NecklineStyle.ROUND, SleeveStyle.SHORT, HemStyle.STRAIGHT, PatternStyle.COLOR_BLOCK, DetailStyle.CLEAN_MINIMAL, 0xFFFEE5EA, "Rose Ringer", desc = "Retro contrast collar and sleeve rib binding."),
                VariationSpec("Square-Neck Fitted Tee", GarmentSilhouette.TSHIRT, NecklineStyle.SQUARE, SleeveStyle.SHORT, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.CLEAN_MINIMAL, 0xFF3E4554, "Charcoal", desc = "Clean architectural square-neck stretch tee."),
                VariationSpec("Long-Sleeve Henly Button Tee", GarmentSilhouette.TSHIRT, NecklineStyle.ROUND, SleeveStyle.LONG_CUFF, HemStyle.CURVED, PatternStyle.RIBBED_KNIT, DetailStyle.PEARL_BUTTONS, 0xFFEEDCC8, "Oatmeal", desc = "Cozy ribbed long-sleeve tee with 3-button placket."),
                VariationSpec("Raglan Sporty Color-Block Tee", GarmentSilhouette.TSHIRT, NecklineStyle.ROUND, SleeveStyle.THREE_QUARTER, HemStyle.CURVED, PatternStyle.COLOR_BLOCK, DetailStyle.CLEAN_MINIMAL, 0xFFA4CBE8, "Sky Raglan", desc = "Contrast sleeve raglan baseball silhouette."),
                VariationSpec("Polka Heart Print Cotton Tee", GarmentSilhouette.TSHIRT, NecklineStyle.ROUND, SleeveStyle.SHORT, HemStyle.STRAIGHT, PatternStyle.POLKA_DOTS, DetailStyle.CLEAN_MINIMAL, 0xFFFCE4EC, "Blossom Dot", desc = "Playful micro-polka everyday tee."),
                VariationSpec("Knot-Front Weekend Tee", GarmentSilhouette.TOP_CROP, NecklineStyle.V_NECK, SleeveStyle.SHORT, HemStyle.TIED_WAIST, PatternStyle.SOLID, DetailStyle.BOW_ACCENT, 0xFFFAD0B4, "Peach", desc = "Twisted front-knot hem for high-waist jeans."),
                VariationSpec("Botanical Graphic Pocket Tee", GarmentSilhouette.TSHIRT, NecklineStyle.ROUND, SleeveStyle.SHORT, HemStyle.STRAIGHT, PatternStyle.FLORAL_BOTANICAL, DetailStyle.CHEST_POCKETS, 0xFFCBE5D0, "Sage Flora", desc = "Fresh garden-motif jersey tee."),
                VariationSpec("Mock-Neck Minimalist Tee", GarmentSilhouette.TSHIRT, NecklineStyle.TURTLENECK, SleeveStyle.SHORT, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.CLEAN_MINIMAL, 0xFF1F242D, "Ink Black", desc = "Sleek high mock-neck short sleeve top."),
                VariationSpec("Puff-Shoulder Jersey Tee", GarmentSilhouette.TSHIRT, NecklineStyle.ROUND, SleeveStyle.PUFF_SHORT, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.CLEAN_MINIMAL, 0xFFE5A4C4, "Orchid Pink", desc = "Soft tee elevated with gathered puff shoulders."),
                VariationSpec("Tunic-Length Modest Tee", GarmentSilhouette.TOP_TUNIC, NecklineStyle.ROUND, SleeveStyle.LONG_CUFF, HemStyle.CURVED, PatternStyle.SOLID, DetailStyle.CLEAN_MINIMAL, 0xFF9EBAD1, "Slate Sky", desc = "Extended curved hem for effortless coverage."),
                VariationSpec("Ruffle-Hem Peplum Tee", GarmentSilhouette.TOP_PEPLUM, NecklineStyle.ROUND, SleeveStyle.SHORT, HemStyle.PEPLUM_FLARE, PatternStyle.SOLID, DetailStyle.RUFFLE_TRIM, 0xFFF4C2D7, "Candy Rose", desc = "Casual cotton tee finished with sweet hem ruffle."),
                VariationSpec("Gingham Check Soft Tee", GarmentSilhouette.TSHIRT, NecklineStyle.SQUARE, SleeveStyle.CAP, HemStyle.STRAIGHT, PatternStyle.GINGHAM_PLAID, DetailStyle.CLEAN_MINIMAL, 0xFFF9D5B8, "Honey Check", desc = "Crisp picnic-check lightweight knit tee."),
                VariationSpec("Wrap-Front Ribbed Tee", GarmentSilhouette.BLOUSE_WRAP, NecklineStyle.WRAP_V, SleeveStyle.LONG_CUFF, HemStyle.TIED_WAIST, PatternStyle.RIBBED_KNIT, DetailStyle.BELT_SASH, 0xFFC5B4E3, "Periwinkle", desc = "Ballet-inspired wrap jersey tee."),
                VariationSpec("Vertical Ribbed Long Tee", GarmentSilhouette.TSHIRT, NecklineStyle.BOAT, SleeveStyle.LONG_CUFF, HemStyle.STRAIGHT, PatternStyle.VERTICAL_STRIPES, DetailStyle.CLEAN_MINIMAL, 0xFFF5E6D3, "Cream Stripe", desc = "Fine vertical rib texture with sleek boat neckline."),
                VariationSpec("Embroidery Trim Pocket Tee", GarmentSilhouette.TSHIRT, NecklineStyle.ROUND, SleeveStyle.SHORT, HemStyle.STRAIGHT, PatternStyle.EMBROIDERY_TRIM, DetailStyle.CHEST_POCKETS, 0xFFE0F2F1, "Sea Glass", desc = "Stitched floral detail along the chest pocket.")
            )
        )

        val tops = mapVariations(
            "top", "Tops", OutfitSlot.UPPER,
            listOf(
                VariationSpec("Rose Petal Peplum Top", GarmentSilhouette.TOP_PEPLUM, NecklineStyle.ROUND, SleeveStyle.PUFF_SHORT, HemStyle.PEPLUM_FLARE, PatternStyle.SOLID, DetailStyle.RUFFLE_TRIM, 0xFFF29BB6, "Rose Pink", desc = "Flared peplum waist top with delicate short puff sleeves."),
                VariationSpec("Mint Pleated Longline Tunic", GarmentSilhouette.TOP_TUNIC, NecklineStyle.MANDARIN_COLLAR, SleeveStyle.THREE_QUARTER, HemStyle.CURVED, PatternStyle.SOLID, DetailStyle.PLEAT_FOLDS, 0xFFB8E6D1, "Mint", desc = "Modest pleated tunic ideal with trousers or skirts."),
                VariationSpec("Sweetheart Corset Crop Top", GarmentSilhouette.TOP_CROP, NecklineStyle.SWEETHEART, SleeveStyle.SLEEVELESS, HemStyle.CROPPED, PatternStyle.SOLID, DetailStyle.BUTTON_PLACKET, 0xFFE8A4C4, "Blossom", desc = "Structured sweetheart bodice with button front."),
                VariationSpec("Smocked Peplum Camisole", GarmentSilhouette.TOP_PEPLUM, NecklineStyle.SQUARE, SleeveStyle.SLEEVELESS, HemStyle.PEPLUM_FLARE, PatternStyle.FLORAL_BOTANICAL, DetailStyle.RUFFLE_TRIM, 0xFFFDE3B4, "Sunbeam", desc = "Breezy floral camisole with ruffled peplum skirt."),
                VariationSpec("Ballet Wrap Knit Top", GarmentSilhouette.BLOUSE_WRAP, NecklineStyle.WRAP_V, SleeveStyle.LONG_CUFF, HemStyle.TIED_WAIST, PatternStyle.RIBBED_KNIT, DetailStyle.BELT_SASH, 0xFFE8C8D8, "Ballet Slipper", desc = "Soft rib-knit wrap top tied cleanly at the waist."),
                VariationSpec("Ribbed Halter-Feel Tank Top", GarmentSilhouette.TOP_CROP, NecklineStyle.ROUND, SleeveStyle.SLEEVELESS, HemStyle.CROPPED, PatternStyle.RIBBED_KNIT, DetailStyle.CLEAN_MINIMAL, 0xFFF8F6F2, "Milk White", desc = "Sleek sleeveless basic for layering under blazers."),
                VariationSpec("Bell-Sleeve Boho Tunic Top", GarmentSilhouette.TOP_TUNIC, NecklineStyle.V_NECK, SleeveStyle.BELL, HemStyle.CURVED, PatternStyle.EMBROIDERY_TRIM, DetailStyle.BOW_ACCENT, 0xFFFAD7C0, "Terracotta Mist", desc = "Bohemian bell sleeves with embroidered neckline."),
                VariationSpec("Gingham Square-Neck Top", GarmentSilhouette.TOP_PEPLUM, NecklineStyle.SQUARE, SleeveStyle.PUFF_SHORT, HemStyle.PEPLUM_FLARE, PatternStyle.GINGHAM_PLAID, DetailStyle.BOW_ACCENT, 0xFFA4CBE8, "Sky Gingham", desc = "Summery check pattern with cinched peplum waist."),
                VariationSpec("Belted Safari Utility Top", GarmentSilhouette.TOP_TUNIC, NecklineStyle.SHIRT_LAPEL, SleeveStyle.SHORT, HemStyle.BELTED, PatternStyle.SOLID, DetailStyle.CHEST_POCKETS, 0xFFD9C5A8, "Khaki Cream", desc = "Structured short-sleeve belted tunic."),
                VariationSpec("Polka-Dot Tie-Shoulder Top", GarmentSilhouette.TOP_CROP, NecklineStyle.SQUARE, SleeveStyle.SLEEVELESS, HemStyle.STRAIGHT, PatternStyle.POLKA_DOTS, DetailStyle.BOW_ACCENT, 0xFF3E4A61, "Navy Dot", desc = "Playful tied shoulder straps and cropped cut."),
                VariationSpec("Color-Block Structured Top", GarmentSilhouette.TOP_PEPLUM, NecklineStyle.BOAT, SleeveStyle.THREE_QUARTER, HemStyle.STRAIGHT, PatternStyle.COLOR_BLOCK, DetailStyle.CLEAN_MINIMAL, 0xFFD5B8F6, "Lilac Block", desc = "Modern color-blocked top with boat collar."),
                VariationSpec("Pearl-Trimmed Evening Top", GarmentSilhouette.BLOUSE_PUFF, NecklineStyle.ROUND, SleeveStyle.CAP, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.PEARL_BUTTONS, 0xFF7B2850, "Plum Wine", desc = "Deep jewel-tone top accented with pearl trims."),
                VariationSpec("Striped Wrap-Waist Top", GarmentSilhouette.BLOUSE_WRAP, NecklineStyle.WRAP_V, SleeveStyle.SHORT, HemStyle.TIED_WAIST, PatternStyle.VERTICAL_STRIPES, DetailStyle.BELT_SASH, 0xFFB8D4EB, "Coastal Stripe", desc = "Crisp vertical stripe wrap top for sunny outings."),
                VariationSpec("Turtleneck Sleeveless Shell Top", GarmentSilhouette.TSHIRT, NecklineStyle.TURTLENECK, SleeveStyle.SLEEVELESS, HemStyle.STRAIGHT, PatternStyle.RIBBED_KNIT, DetailStyle.CLEAN_MINIMAL, 0xFF2B2830, "Onyx", desc = "Minimal sleeveless knit shell for polished layering."),
                VariationSpec("Double-Tiered Chiffon Top", GarmentSilhouette.TOP_PEPLUM, NecklineStyle.V_NECK, SleeveStyle.BELL, HemStyle.PEPLUM_FLARE, PatternStyle.SOLID, DetailStyle.RUFFLE_TRIM, 0xFFF5B0CB, "Cherry Blossom", desc = "Flowing double-tier hem with airy bell sleeves."),
                VariationSpec("Ruched Front Satin Crop Top", GarmentSilhouette.TOP_CROP, NecklineStyle.SWEETHEART, SleeveStyle.PUFF_LONG, HemStyle.CROPPED, PatternStyle.SOLID, DetailStyle.PLEAT_FOLDS, 0xFFA3D4BC, "Sage Silk", desc = "Satin-sheen ruched bodice with long puff sleeves."),
                VariationSpec("Asymmetric Drape Tunic", GarmentSilhouette.TOP_TUNIC, NecklineStyle.BOAT, SleeveStyle.KIMONO, HemStyle.CURVED, PatternStyle.SOLID, DetailStyle.PLEAT_FOLDS, 0xFFE0BBE4, "Orchid Haze", desc = "Modest flowing drape tunic with kimono sleeves."),
                VariationSpec("Zip-Front Ribbed Sport Top", GarmentSilhouette.TOP_CROP, NecklineStyle.MANDARIN_COLLAR, SleeveStyle.LONG_CUFF, HemStyle.CROPPED, PatternStyle.RIBBED_KNIT, DetailStyle.ZIPPER_FRONT, 0xFFCFE2F3, "Ice Blue", desc = "Quarter-zip athleisure ribbed top."),
                VariationSpec("Floral Lace-Up Peplum Top", GarmentSilhouette.TOP_PEPLUM, NecklineStyle.SWEETHEART, SleeveStyle.CAP, HemStyle.PEPLUM_FLARE, PatternStyle.FLORAL_BOTANICAL, DetailStyle.LACE_UP, 0xFFFCE4D6, "Apricot Bloom", desc = "Cottagecore lace-up detail over floral fabric."),
                VariationSpec("Classic Boat-Neck 3/4 Top", GarmentSilhouette.TSHIRT, NecklineStyle.BOAT, SleeveStyle.THREE_QUARTER, HemStyle.STRAIGHT, PatternStyle.HORIZONTAL_STRIPES, DetailStyle.CLEAN_MINIMAL, 0xFFF4D9E7, "Petal Stripe", desc = "Classic French-style striped 3/4-sleeve top.")
            )
        )

        val pants = mapVariations(
            "pant", "Pants", OutfitSlot.LOWER,
            listOf(
                VariationSpec("Champagne Wide-Leg Pants", GarmentSilhouette.TROUSERS_WIDE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.PLEAT_FOLDS, 0xFFEADBC0, "Champagne", desc = "High-waisted flowing wide-leg pants."),
                VariationSpec("Straight Tailored Ankle Pants", GarmentSilhouette.PANTS_STRAIGHT, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CROPPED, PatternStyle.SOLID, DetailStyle.CHEST_POCKETS, 0xFF4F5461, "Slate", desc = "Clean ankle-skimming straight cut."),
                VariationSpec("Belted Paperbag Waist Pants", GarmentSilhouette.TROUSERS_PLEATED, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CUFFED, PatternStyle.SOLID, DetailStyle.BELT_SASH, 0xFFD99BB6, "Mauve", desc = "Cinch-tie paperbag waistband with tapered legs."),
                VariationSpec("Cargo Utility Relaxed Pants", GarmentSilhouette.PANTS_STRAIGHT, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CUFFED, PatternStyle.SOLID, DetailStyle.CHEST_POCKETS, 0xFF9EB39C, "Olive Sage", desc = "Relaxed utility pants with side flap pockets."),
                VariationSpec("Vertical Stripe Linen Palazzo", GarmentSilhouette.TROUSERS_WIDE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.MAXI_SWEEP, PatternStyle.VERTICAL_STRIPES, DetailStyle.BELT_SASH, 0xFFF3ECE1, "Ivory Stripe", desc = "Breezy wide palazzo with elongating stripes."),
                VariationSpec("Gingham Cigarette Crop Pants", GarmentSilhouette.PANTS_STRAIGHT, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CROPPED, PatternStyle.GINGHAM_PLAID, DetailStyle.BUTTON_PLACKET, 0xFFB5C7D9, "Blue Check", desc = "Tailored cropped plaid silhouette."),
                VariationSpec("Pleated Front Everyday Pants", GarmentSilhouette.TROUSERS_PLEATED, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.PLEAT_FOLDS, 0xFF282B33, "Charcoal", desc = "Twin front pleats for structured movement."),
                VariationSpec("Ribbed Knit Lounge Pants", GarmentSilhouette.TROUSERS_WIDE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.RIBBED_KNIT, DetailStyle.BELT_SASH, 0xFFE6D5C3, "Oat", desc = "Soft rib-knit relaxed drawstring pants."),
                VariationSpec("Button-Tab Sailor Pants", GarmentSilhouette.TROUSERS_WIDE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.DOUBLE_BREASTED, 0xFF2D4263, "Marine", desc = "High-rise sailor pants with twin button rows."),
                VariationSpec("Pastel Jogger-Cuff Pants", GarmentSilhouette.PANTS_STRAIGHT, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CUFFED, PatternStyle.SOLID, DetailStyle.BELT_SASH, 0xFFE9C9D8, "Blush", desc = "Comfortable gathered-ankle casual pants."),
                VariationSpec("Floral Breezy Culottes", GarmentSilhouette.TROUSERS_WIDE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CROPPED, PatternStyle.FLORAL_BOTANICAL, DetailStyle.PLEAT_FOLDS, 0xFFF7DCE4, "Blossom", desc = "Mid-calf wide cropped culotte pants."),
                VariationSpec("Contrast Piping Track Pants", GarmentSilhouette.PANTS_STRAIGHT, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.COLOR_BLOCK, DetailStyle.ZIPPER_FRONT, 0xFF3E3A4B, "Plum Track", desc = "Sporty side-panel tailored pants."),
                VariationSpec("Polka Wide-Flow Pants", GarmentSilhouette.TROUSERS_WIDE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.MAXI_SWEEP, PatternStyle.POLKA_DOTS, DetailStyle.CLEAN_MINIMAL, 0xFF273043, "Midnight Dot", desc = "Fluid evening trousers with micro dots."),
                VariationSpec("Chino Cuffed Daily Pants", GarmentSilhouette.PANTS_STRAIGHT, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CUFFED, PatternStyle.SOLID, DetailStyle.CHEST_POCKETS, 0xFFD9C2A3, "Sand Chino", desc = "Versatile cuffed cotton twill chinos."),
                VariationSpec("High-Rise Crepe Bootcut Pants", GarmentSilhouette.TROUSERS_WIDE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.CLEAN_MINIMAL, 0xFF7B2850, "Berry", desc = "Sleek flared crepe silhouette."),
                VariationSpec("Embroidered Hem Linen Pants", GarmentSilhouette.PANTS_STRAIGHT, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CROPPED, PatternStyle.EMBROIDERY_TRIM, DetailStyle.CLEAN_MINIMAL, 0xFFF9F3EA, "Ecru", desc = "Relaxed summer linen with subtle hem embroidery."),
                VariationSpec("Buckle-Waist Structured Pants", GarmentSilhouette.TROUSERS_PLEATED, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.BUCKLE_STRAP, 0xFF6B5B53, "Taupe", desc = "Polished metallic-buckle belt waistband."),
                VariationSpec("Satin Evening Wide Pants", GarmentSilhouette.TROUSERS_WIDE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.MAXI_SWEEP, PatternStyle.SOLID, DetailStyle.CLEAN_MINIMAL, 0xFFCDB4F6, "Lilac Satin", desc = "Luminous flowing drape pants."),
                VariationSpec("Wrap-Front Culotte Pants", GarmentSilhouette.TROUSERS_WIDE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CROPPED, PatternStyle.SOLID, DetailStyle.BOW_ACCENT, 0xFFA3D4BC, "Sage", desc = "Overlapping origami-fold front culottes."),
                VariationSpec("Pearl-Button High Waist Pants", GarmentSilhouette.PANTS_STRAIGHT, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.PEARL_BUTTONS, 0xFFF4B6C2, "Petal", desc = "Straight pants accented by twin waist pearls.")
            )
        )

        val trousers = mapVariations(
            "trouser", "Trousers", OutfitSlot.LOWER,
            listOf(
                VariationSpec("Charcoal Office Slacks", GarmentSilhouette.PANTS_STRAIGHT, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.PLEAT_FOLDS, 0xFF5A5662, "Charcoal", desc = "Structured ankle-length office trousers."),
                VariationSpec("Executive Double-Pleat Trousers", GarmentSilhouette.TROUSERS_PLEATED, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.PLEAT_FOLDS, 0xFF2E3440, "Midnight", desc = "Sharp twin-pleated tailored trousers."),
                VariationSpec("Ivory Palazzo Dress Trousers", GarmentSilhouette.TROUSERS_WIDE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.MAXI_SWEEP, PatternStyle.SOLID, DetailStyle.CLEAN_MINIMAL, 0xFFF6EFE6, "Ivory", desc = "Full-length flowing tailored palazzo."),
                VariationSpec("Pinstripe Power Trousers", GarmentSilhouette.TROUSERS_PLEATED, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.VERTICAL_STRIPES, DetailStyle.BUTTON_PLACKET, 0xFF394867, "Navy Stripe", desc = "Tailored vertical pinstripe work trousers."),
                VariationSpec("Checkered Heritage Trousers", GarmentSilhouette.PANTS_STRAIGHT, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CUFFED, PatternStyle.GINGHAM_PLAID, DetailStyle.CHEST_POCKETS, 0xFFB8A398, "Mocha Check", desc = "Classic glen-check cuffed trousers."),
                VariationSpec("Sash-Belted High Trousers", GarmentSilhouette.TROUSERS_PLEATED, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CROPPED, PatternStyle.SOLID, DetailStyle.BELT_SASH, 0xFFE3A6BA, "Dusty Rose", desc = "Soft blush office trousers with waist tie."),
                VariationSpec("Split-Hem Tailored Trousers", GarmentSilhouette.PANTS_STRAIGHT, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.CLEAN_MINIMAL, 0xFF1F242D, "Obsidian", desc = "Sleek trousers with subtle front ankle slit."),
                VariationSpec("Creme Linen Pleated Trousers", GarmentSilhouette.TROUSERS_WIDE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CUFFED, PatternStyle.SOLID, DetailStyle.PLEAT_FOLDS, 0xFFEDE0CC, "Almond", desc = "Relaxed wide tailored summer trousers."),
                VariationSpec("Emerald Wide-Leg Trousers", GarmentSilhouette.TROUSERS_WIDE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.BUCKLE_STRAP, 0xFF2E7D6B, "Emerald", desc = "Rich tailored trousers with gold buckle waist."),
                VariationSpec("Tapered Peg-Leg Trousers", GarmentSilhouette.PANTS_STRAIGHT, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CROPPED, PatternStyle.SOLID, DetailStyle.PLEAT_FOLDS, 0xFF8C7A8E, "Plum Mist", desc = "Classic tapered silhouette above the ankle."),
                VariationSpec("Color-Block Tuxedo Trousers", GarmentSilhouette.PANTS_STRAIGHT, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.COLOR_BLOCK, DetailStyle.CLEAN_MINIMAL, 0xFF24242C, "Noir Satin", desc = "Formal satin side-stripe dress trousers."),
                VariationSpec("Flared Tailored Trousers", GarmentSilhouette.TROUSERS_WIDE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.MAXI_SWEEP, PatternStyle.SOLID, DetailStyle.CLEAN_MINIMAL, 0xFFD99BB6, "Orchid", desc = "Leg-lengthening tailored flare trousers."),
                VariationSpec("Button-Fly Structured Trousers", GarmentSilhouette.PANTS_STRAIGHT, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.BUTTON_PLACKET, 0xFF6B819E, "Steel Blue", desc = "Exposed horn-button fly detail."),
                VariationSpec("Camel Wool-Blend Trousers", GarmentSilhouette.TROUSERS_PLEATED, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CUFFED, PatternStyle.SOLID, DetailStyle.CHEST_POCKETS, 0xFFCFA77E, "Camel", season = "Autumn", desc = "Warm camel winter trousers with turn-up cuffs."),
                VariationSpec("Cropped Culotte Dress Trousers", GarmentSilhouette.TROUSERS_WIDE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CROPPED, PatternStyle.SOLID, DetailStyle.BELT_SASH, 0xFFCDB4F6, "Lavender", desc = "Breezy office-ready culotte trousers."),
                VariationSpec("Double-Button Waist Trousers", GarmentSilhouette.TROUSERS_PLEATED, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.DOUBLE_BREASTED, 0xFFF1E3D3, "Cream", desc = "Double-breasted front closure dress trousers."),
                VariationSpec("Micro-Dot Crepe Trousers", GarmentSilhouette.PANTS_STRAIGHT, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CROPPED, PatternStyle.POLKA_DOTS, DetailStyle.CLEAN_MINIMAL, 0xFF474E5E, "Slate Dot", desc = "Subtle micro-dot tailored crepe."),
                VariationSpec("Utility Pocket Dress Trousers", GarmentSilhouette.PANTS_STRAIGHT, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.CHEST_POCKETS, 0xFF839B8B, "Sage Twill", desc = "Smart casual twill with side pockets."),
                VariationSpec("Rosewood Wide Dress Trousers", GarmentSilhouette.TROUSERS_WIDE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.MAXI_SWEEP, PatternStyle.SOLID, DetailStyle.PLEAT_FOLDS, 0xFFA64D69, "Rosewood", desc = "Dramatic wide leg for formal events."),
                VariationSpec("Ribbed Knit Tailored Trousers", GarmentSilhouette.PANTS_STRAIGHT, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.RIBBED_KNIT, DetailStyle.CLEAN_MINIMAL, 0xFFD9C7B8, "Latte", desc = "Polished knit trousers with vertical drape.")
            )
        )

        val jeans = mapVariations(
            "jean", "Jeans", OutfitSlot.LOWER,
            listOf(
                VariationSpec("Powder Blue Mom Jeans", GarmentSilhouette.JEANS_MOM, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CROPPED, PatternStyle.SOLID, DetailStyle.DENIM_STITCH, 0xFFA4CBE8, "Powder Blue", desc = "Classic high-waisted relaxed mom jeans."),
                VariationSpec("Indigo High-Rise Straight Jeans", GarmentSilhouette.JEANS_MOM, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.DENIM_STITCH, 0xFF4B6587, "Indigo", desc = "Clean dark-wash straight denim."),
                VariationSpec("70s Wide-Flare Denim Jeans", GarmentSilhouette.JEANS_FLARE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.MAXI_SWEEP, PatternStyle.SOLID, DetailStyle.DENIM_STITCH, 0xFF5D7EA3, "Vintage Blue", desc = "Fitted knee flowing into a wide flare."),
                VariationSpec("Ivory Ecru Straight Jeans", GarmentSilhouette.JEANS_MOM, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.RAW_EDGE, PatternStyle.SOLID, DetailStyle.DENIM_STITCH, 0xFFF3ECE0, "Ecru", desc = "Neutral raw-hem cotton denim."),
                VariationSpec("Blush Pastel Wide Jeans", GarmentSilhouette.JEANS_FLARE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.DENIM_STITCH, 0xFFF4C2D0, "Pastel Pink", desc = "Playful pink-dyed wide denim."),
                VariationSpec("Turn-Up Cuff Boyfriend Jeans", GarmentSilhouette.JEANS_MOM, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CUFFED, PatternStyle.SOLID, DetailStyle.DENIM_STITCH, 0xFF8BB2D6, "Sky Wash", desc = "Relaxed cuffed-ankle boyfriend denim."),
                VariationSpec("Noir Black High-Waist Jeans", GarmentSilhouette.JEANS_MOM, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.DENIM_STITCH, 0xFF282B32, "Noir", desc = "Sleek charcoal-black everyday denim."),
                VariationSpec("Contrast Seam Carpenter Jeans", GarmentSilhouette.JEANS_FLARE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.COLOR_BLOCK, DetailStyle.CHEST_POCKETS, 0xFF4F6F94, "Cobalt", desc = "Workwear denim with topstitch seams & pockets."),
                VariationSpec("Button-Fly Vintage Mom Jeans", GarmentSilhouette.JEANS_MOM, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CROPPED, PatternStyle.SOLID, DetailStyle.BUTTON_PLACKET, 0xFF7EA6CC, "Mid Wash", desc = "Exposed metallic button fly denim."),
                VariationSpec("Pearl-Embellished Denim", GarmentSilhouette.JEANS_MOM, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CROPPED, PatternStyle.EMBROIDERY_TRIM, DetailStyle.PEARL_BUTTONS, 0xFF9BC0E2, "Light Blue", desc = "Delicate pearl accents down the leg."),
                VariationSpec("Belted Paperbag Waist Jeans", GarmentSilhouette.JEANS_MOM, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CUFFED, PatternStyle.SOLID, DetailStyle.BELT_SASH, 0xFF6B8FB5, "Ocean", desc = "Tie-belt high waisted denim."),
                VariationSpec("Patchwork Two-Tone Jeans", GarmentSilhouette.JEANS_FLARE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.RAW_EDGE, PatternStyle.COLOR_BLOCK, DetailStyle.DENIM_STITCH, 0xFF7B9FC4, "Two-Tone", desc = "Two-tone contrast leg paneling."),
                VariationSpec("Lavender Pastel Denim Jeans", GarmentSilhouette.JEANS_MOM, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.DENIM_STITCH, 0xFFCDB4F6, "Lilac", desc = "Soft pastel lilac garment-dyed jeans."),
                VariationSpec("Floral Embroidered Mom Jeans", GarmentSilhouette.JEANS_MOM, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CUFFED, PatternStyle.FLORAL_BOTANICAL, DetailStyle.DENIM_STITCH, 0xFF83A7CA, "Garden Blue", desc = "Botanical stitched accents along the pockets."),
                VariationSpec("Mint Sage Twill Jeans", GarmentSilhouette.JEANS_MOM, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.DENIM_STITCH, 0xFFA3D4BC, "Mint Sage", desc = "Spring-ready sage-dyed denim."),
                VariationSpec("Deep Bootcut Flare Jeans", GarmentSilhouette.JEANS_FLARE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.DENIM_STITCH, 0xFF334968, "Deep Rinse", desc = "Classic elongated bootcut denim."),
                VariationSpec("Pinstripe Hickory Jeans", GarmentSilhouette.JEANS_MOM, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.VERTICAL_STRIPES, DetailStyle.DENIM_STITCH, 0xFFD9E6F2, "Hickory Stripe", desc = "Heritage striped utility denim."),
                VariationSpec("Cropped Kick-Flare Jeans", GarmentSilhouette.JEANS_FLARE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CROPPED, PatternStyle.SOLID, DetailStyle.DENIM_STITCH, 0xFF86ACD1, "Cloud Blue", desc = "Ankle-grazing subtle flare leg."),
                VariationSpec("Mocha Espresso Straight Jeans", GarmentSilhouette.JEANS_MOM, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.DENIM_STITCH, 0xFF7E5F51, "Mocha", desc = "Rich earth-toned straight denim."),
                VariationSpec("Double-Pocket Cargo Jeans", GarmentSilhouette.JEANS_FLARE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CUFFED, PatternStyle.SOLID, DetailStyle.CHEST_POCKETS, 0xFF6B85A6, "Slate Denim", desc = "Relaxed wide cargo jeans with utility pockets.")
            )
        )

        val skirts = mapVariations(
            "skirt", "Skirts", OutfitSlot.LOWER,
            listOf(
                VariationSpec("Lilac Sunray Pleated Midi Skirt", GarmentSilhouette.SKIRT_PLEATED, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.MIDI_FLARE, PatternStyle.SOLID, DetailStyle.PLEAT_FOLDS, 0xFFCDB4F6, "Lilac", desc = "Flowing accordion-pleated midi silhouette."),
                VariationSpec("Cream Floral A-Line Skirt", GarmentSilhouette.SKIRT_ALINE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.MAXI_SWEEP, PatternStyle.FLORAL_BOTANICAL, DetailStyle.CLEAN_MINIMAL, 0xFFF5E5C6, "Cream", desc = "Breezy ankle-grazing A-line floral skirt."),
                VariationSpec("Tailored Pencil Work Skirt", GarmentSilhouette.SKIRT_PENCIL, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.BUCKLE_STRAP, 0xFF3E4554, "Charcoal", desc = "Sleek knee-length pencil skirt with waist belt."),
                VariationSpec("Tiered Cottagecore Maxi Skirt", GarmentSilhouette.SKIRT_TIERED, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.MAXI_SWEEP, PatternStyle.SOLID, DetailStyle.RUFFLE_TRIM, 0xFFF7C5D8, "Blush Rose", desc = "Three-tier gathered cotton maxi skirt."),
                VariationSpec("Button-Front Denim A-Line Skirt", GarmentSilhouette.SKIRT_ALINE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.BUTTON_PLACKET, 0xFF7B9FC4, "Denim Blue", desc = "Center button-down A-line midi skirt."),
                VariationSpec("Gingham Picnic Wrap Skirt", GarmentSilhouette.SKIRT_ALINE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.MIDI_FLARE, PatternStyle.GINGHAM_PLAID, DetailStyle.BOW_ACCENT, 0xFFFCD6BA, "Peach Check", desc = "Playful wrap-tie check skirt."),
                VariationSpec("Polka-Dot Satin Slip Skirt", GarmentSilhouette.SKIRT_PENCIL, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.MIDI_FLARE, PatternStyle.POLKA_DOTS, DetailStyle.CLEAN_MINIMAL, 0xFF2B3242, "Midnight Dot", desc = "Bias-cut draped midi skirt with dots."),
                VariationSpec("Tartan Pleated Mini/Knee Skirt", GarmentSilhouette.SKIRT_PLEATED, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CROPPED, PatternStyle.GINGHAM_PLAID, DetailStyle.BUCKLE_STRAP, 0xFFA64D69, "Berry Plaid", desc = "Crisp knife pleats with side buckle."),
                VariationSpec("Mint Smocked Tiered Skirt", GarmentSilhouette.SKIRT_TIERED, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.MIDI_FLARE, PatternStyle.FLORAL_BOTANICAL, DetailStyle.RUFFLE_TRIM, 0xFFB8E6D1, "Mint", desc = "Tiered floral skirt with ruffled seams."),
                VariationSpec("Belted Safari Midi Skirt", GarmentSilhouette.SKIRT_ALINE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.BELT_SASH, 0xFFD9C2A3, "Sand", desc = "Structured cotton skirt with pockets & sash."),
                VariationSpec("Pearl-Trimmed Tweed Skirt", GarmentSilhouette.SKIRT_PENCIL, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CROPPED, PatternStyle.COLOR_BLOCK, DetailStyle.PEARL_BUTTONS, 0xFFF5ECEE, "Chanel Cream", desc = "Tailored tweed-feel skirt with faux pearl buttons."),
                VariationSpec("Color-Block Pleated Maxi", GarmentSilhouette.SKIRT_PLEATED, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.MAXI_SWEEP, PatternStyle.COLOR_BLOCK, DetailStyle.PLEAT_FOLDS, 0xFFE59EB8, "Rose & Cream", desc = "Dramatic contrast-hem pleated maxi skirt."),
                VariationSpec("Vertical Stripe Linen Skirt", GarmentSilhouette.SKIRT_ALINE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.MIDI_FLARE, PatternStyle.VERTICAL_STRIPES, DetailStyle.BUTTON_PLACKET, 0xFFC7E2F6, "Sky Stripe", desc = "Breezy button-placket striped summer skirt."),
                VariationSpec("Ribbed Knit Tube Midi Skirt", GarmentSilhouette.SKIRT_PENCIL, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.MIDI_FLARE, PatternStyle.RIBBED_KNIT, DetailStyle.CLEAN_MINIMAL, 0xFFE6D5C3, "Oatmeal", desc = "Soft cozy knit column skirt."),
                VariationSpec("Embroidered Eyelet Tiered Skirt", GarmentSilhouette.SKIRT_TIERED, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.MAXI_SWEEP, PatternStyle.EMBROIDERY_TRIM, DetailStyle.RUFFLE_TRIM, 0xFFFFFFFF, "White Eyelet", desc = "Delicate broderie tiered summer skirt."),
                VariationSpec("Ribbon-Tie Wrap Skirt", GarmentSilhouette.SKIRT_ALINE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.MIDI_FLARE, PatternStyle.SOLID, DetailStyle.BOW_ACCENT, 0xFFD99BB6, "Mauve", desc = "Draped wrap silhouette with bow waist tie."),
                VariationSpec("Pleated Tennis Skater Skirt", GarmentSilhouette.SKIRT_PLEATED, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CROPPED, PatternStyle.COLOR_BLOCK, DetailStyle.PLEAT_FOLDS, 0xFFFDF8FA, "White Trim", desc = "Crisp sporty box-pleat flared skirt."),
                VariationSpec("Burgundy Velvet Pencil Skirt", GarmentSilhouette.SKIRT_PENCIL, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.ZIPPER_FRONT, 0xFF7B2850, "Burgundy", season = "Winter", desc = "Rich evening pencil skirt with zip detail."),
                VariationSpec("Buttercream Circle Midi Skirt", GarmentSilhouette.SKIRT_ALINE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.MIDI_FLARE, PatternStyle.SOLID, DetailStyle.PLEAT_FOLDS, 0xFFFDF0B8, "Butter", desc = "Full-circle twirl skirt for cheerful days."),
                VariationSpec("Utility Pocket Cargo Skirt", GarmentSilhouette.SKIRT_PENCIL, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.MIDI_FLARE, PatternStyle.SOLID, DetailStyle.CHEST_POCKETS, 0xFF839B8B, "Olive", desc = "Straight cargo-pocket midi skirt.")
            )
        )

        val dresses = mapVariations(
            "dress", "Dresses", OutfitSlot.UPPER,
            listOf(
                VariationSpec("Orchid Evening Maxi Gown", GarmentSilhouette.DRESS_MAXI, NecklineStyle.SWEETHEART, SleeveStyle.SLEEVELESS, HemStyle.MAXI_SWEEP, PatternStyle.SOLID, DetailStyle.PLEAT_FOLDS, 0xFFE582AF, "Orchid", desc = "Graceful draped maxi gown for weddings & galas."),
                VariationSpec("Sage Cottage Tiered Midi Dress", GarmentSilhouette.DRESS_TIERED, NecklineStyle.SQUARE, SleeveStyle.PUFF_SHORT, HemStyle.MIDI_FLARE, PatternStyle.FLORAL_BOTANICAL, DetailStyle.RUFFLE_TRIM, 0xFFA3D4BC, "Sage", desc = "Smocked bodice with romantic tiered skirt."),
                VariationSpec("Classic Blush A-Line Shirt Dress", GarmentSilhouette.DRESS_ALINE, NecklineStyle.POINTED_COLLAR, SleeveStyle.THREE_QUARTER, HemStyle.BELTED, PatternStyle.SOLID, DetailStyle.BUTTON_PLACKET, 0xFFF4B6C2, "Blush Pink", desc = "Tailored belted shirt dress for work or brunch."),
                VariationSpec("Silk Satin Wrap Midi Dress", GarmentSilhouette.DRESS_WRAP, NecklineStyle.WRAP_V, SleeveStyle.BELL, HemStyle.TIED_WAIST, PatternStyle.SOLID, DetailStyle.BELT_SASH, 0xFFCDB4F6, "Lavender", desc = "Fluid V-neck wrap dress with fluttering bell sleeves."),
                VariationSpec("Polka-Dot Tea Dress", GarmentSilhouette.DRESS_ALINE, NecklineStyle.PETER_PAN_COLLAR, SleeveStyle.SHORT, HemStyle.MIDI_FLARE, PatternStyle.POLKA_DOTS, DetailStyle.BOW_ACCENT, 0xFF394867, "Navy Dot", desc = "Vintage inspired polka-dot tea-length dress."),
                VariationSpec("Gingham Puff-Sleeve Picnic Dress", GarmentSilhouette.DRESS_TIERED, NecklineStyle.SWEETHEART, SleeveStyle.PUFF_SHORT, HemStyle.MIDI_FLARE, PatternStyle.GINGHAM_PLAID, DetailStyle.BOW_ACCENT, 0xFFF9C5B4, "Peach Check", desc = "Breezy tiered check dress for weekend picnics."),
                VariationSpec("Pinstripe Belted Blazer Dress", GarmentSilhouette.DRESS_ALINE, NecklineStyle.SHIRT_LAPEL, SleeveStyle.LONG_CUFF, HemStyle.BELTED, PatternStyle.VERTICAL_STRIPES, DetailStyle.DOUBLE_BREASTED, 0xFF474E5E, "Charcoal", desc = "Structured double-breasted tailored dress."),
                VariationSpec("Embroidered Eyelet Garden Dress", GarmentSilhouette.DRESS_TIERED, NecklineStyle.ROUND, SleeveStyle.BALLOON, HemStyle.MAXI_SWEEP, PatternStyle.EMBROIDERY_TRIM, DetailStyle.RUFFLE_TRIM, 0xFFFFF8F2, "Ivory", desc = "Eyelet embroidered maxi with airy balloon sleeves."),
                VariationSpec("Velvet Bow Holiday Dress", GarmentSilhouette.DRESS_ALINE, NecklineStyle.BOAT, SleeveStyle.LONG_CUFF, HemStyle.MIDI_FLARE, PatternStyle.SOLID, DetailStyle.BOW_ACCENT, 0xFF7B2850, "Wine Berry", season = "Winter", desc = "Rich evening dress with waist velvet bow."),
                VariationSpec("Denim Button-Front Day Dress", GarmentSilhouette.DRESS_ALINE, NecklineStyle.POINTED_COLLAR, SleeveStyle.SHORT, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.DENIM_STITCH, 0xFF7B9FC4, "Denim", desc = "Casual stitched denim utility dress."),
                VariationSpec("Ribbed Knit Sweater Dress", GarmentSilhouette.DRESS_ALINE, NecklineStyle.TURTLENECK, SleeveStyle.LONG_CUFF, HemStyle.MIDI_FLARE, PatternStyle.RIBBED_KNIT, DetailStyle.BELT_SASH, 0xFFD9C7B8, "Oatmeal", season = "Winter", desc = "Warm cozy ribbed knit dress with sash belt."),
                VariationSpec("Kimono-Sleeve Satin Gala Dress", GarmentSilhouette.DRESS_MAXI, NecklineStyle.V_NECK, SleeveStyle.KIMONO, HemStyle.MAXI_SWEEP, PatternStyle.SOLID, DetailStyle.PEARL_BUTTONS, 0xFF2E7D6B, "Emerald", desc = "Regal draped emerald floor-length gown."),
                VariationSpec("Color-Block Mod Shift Dress", GarmentSilhouette.DRESS_ALINE, NecklineStyle.BOAT, SleeveStyle.CAP, HemStyle.STRAIGHT, PatternStyle.COLOR_BLOCK, DetailStyle.CLEAN_MINIMAL, 0xFFF5B0CB, "Rose & Pearl", desc = "Sleek geometric color-blocked day dress."),
                VariationSpec("Floral Wrap Resort Maxi", GarmentSilhouette.DRESS_WRAP, NecklineStyle.WRAP_V, SleeveStyle.CAP, HemStyle.MAXI_SWEEP, PatternStyle.FLORAL_BOTANICAL, DetailStyle.BELT_SASH, 0xFFC7E2F6, "Sky Flora", desc = "Breezy resort maxi with wrap sash."),
                VariationSpec("Ruffle-Tier Princess Gown", GarmentSilhouette.DRESS_MAXI, NecklineStyle.SWEETHEART, SleeveStyle.PUFF_LONG, HemStyle.MAXI_SWEEP, PatternStyle.SOLID, DetailStyle.RUFFLE_TRIM, 0xFFFAD2E1, "Fairytale Pink", desc = "Dreamy floor-length layered tulle-inspired dress."),
                VariationSpec("Mandarin Collar Pleated Dress", GarmentSilhouette.DRESS_ALINE, NecklineStyle.MANDARIN_COLLAR, SleeveStyle.THREE_QUARTER, HemStyle.MIDI_FLARE, PatternStyle.SOLID, DetailStyle.PLEAT_FOLDS, 0xFFEADBC0, "Champagne", desc = "Modest pleated midi dress with clean collar."),
                VariationSpec("Square-Neck Velvet Midi Dress", GarmentSilhouette.DRESS_ALINE, NecklineStyle.SQUARE, SleeveStyle.THREE_QUARTER, HemStyle.MIDI_FLARE, PatternStyle.SOLID, DetailStyle.PEARL_BUTTONS, 0xFF2D4263, "Midnight Navy", desc = "Classic structured midi with pearl bodice buttons."),
                VariationSpec("Striped Coastal Sundress", GarmentSilhouette.DRESS_TIERED, NecklineStyle.SQUARE, SleeveStyle.SLEEVELESS, HemStyle.MIDI_FLARE, PatternStyle.HORIZONTAL_STRIPES, DetailStyle.BOW_ACCENT, 0xFFA4CBE8, "Ocean", desc = "Fresh sleeveless tiered summer dress."),
                VariationSpec("Pussy-Bow Georgette Dress", GarmentSilhouette.DRESS_ALINE, NecklineStyle.BOW_TIE, SleeveStyle.PUFF_LONG, HemStyle.MIDI_FLARE, PatternStyle.POLKA_DOTS, DetailStyle.BOW_ACCENT, 0xFFDF9BB5, "Dusty Mauve", desc = "Romantic neck-tie chiffon midi dress."),
                VariationSpec("Asymmetric Draped Cocktail Dress", GarmentSilhouette.DRESS_WRAP, NecklineStyle.BOAT, SleeveStyle.SLEEVELESS, HemStyle.MIDI_FLARE, PatternStyle.SOLID, DetailStyle.PLEAT_FOLDS, 0xFF3E1F2E, "Plum Noir", desc = "Sculpted evening cocktail silhouette.")
            )
        )

        val threePiece = mapVariations(
            "threepiece", "Three-Piece Outfits", OutfitSlot.UPPER,
            listOf(
                VariationSpec("Blush Jamdani-Trim 3-Piece", GarmentSilhouette.THREE_PIECE_KAMEEZ, NecklineStyle.MANDARIN_COLLAR, SleeveStyle.THREE_QUARTER, HemStyle.STRAIGHT, PatternStyle.EMBROIDERY_TRIM, DetailStyle.PEARL_BUTTONS, 0xFFF4B6C2, "Blush Pink", desc = "Tailored kameez, matching salwar, and draped dupatta."),
                VariationSpec("Mint Chiffon Floral 3-Piece", GarmentSilhouette.THREE_PIECE_KAMEEZ, NecklineStyle.ROUND, SleeveStyle.LONG_CUFF, HemStyle.CURVED, PatternStyle.FLORAL_BOTANICAL, DetailStyle.RUFFLE_TRIM, 0xFFB8E6D1, "Mint", desc = "Airy floral kameez set with sheer flowing dupatta."),
                VariationSpec("Ivory & Gold Eid 3-Piece", GarmentSilhouette.THREE_PIECE_KAMEEZ, NecklineStyle.V_NECK, SleeveStyle.BELL, HemStyle.STRAIGHT, PatternStyle.EMBROIDERY_TRIM, DetailStyle.PEARL_BUTTONS, 0xFFF7EFE2, "Ivory Gold", desc = "Festive embroidered kameez, trouser & gold-border dupatta."),
                VariationSpec("Lavender Tailored Power 3-Piece Suit", GarmentSilhouette.THREE_PIECE_SUIT, NecklineStyle.SHIRT_LAPEL, SleeveStyle.LONG_CUFF, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.BUTTON_PLACKET, 0xFFCDB4F6, "Lavender", desc = "Blazer, waistcoat vest, and tailored dress trousers."),
                VariationSpec("Rosewood Silk Festive 3-Piece", GarmentSilhouette.THREE_PIECE_KAMEEZ, NecklineStyle.BOAT, SleeveStyle.THREE_QUARTER, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.PLEAT_FOLDS, 0xFFA64D69, "Rosewood", desc = "Luminous silk kameez set with contrasting dupatta."),
                VariationSpec("Sky Linen Everyday 3-Piece", GarmentSilhouette.THREE_PIECE_KAMEEZ, NecklineStyle.POINTED_COLLAR, SleeveStyle.THREE_QUARTER, HemStyle.CURVED, PatternStyle.VERTICAL_STRIPES, DetailStyle.BUTTON_PLACKET, 0xFFA4CBE8, "Sky Blue", desc = "Breathable printed cotton three-piece for campus/work."),
                VariationSpec("Emerald Velvet 3-Piece Set", GarmentSilhouette.THREE_PIECE_KAMEEZ, NecklineStyle.MANDARIN_COLLAR, SleeveStyle.LONG_CUFF, HemStyle.STRAIGHT, PatternStyle.EMBROIDERY_TRIM, DetailStyle.PEARL_BUTTONS, 0xFF2E7D6B, "Emerald", season = "Winter", desc = "Regal winter embroidered velvet suit with shawl dupatta."),
                VariationSpec("Pinstripe Office 3-Piece Suit", GarmentSilhouette.THREE_PIECE_SUIT, NecklineStyle.SHIRT_LAPEL, SleeveStyle.LONG_CUFF, HemStyle.STRAIGHT, PatternStyle.VERTICAL_STRIPES, DetailStyle.DOUBLE_BREASTED, 0xFF3E4554, "Charcoal", desc = "Matching pinstripe jacket, inner vest & slacks."),
                VariationSpec("Peach Block-Print 3-Piece", GarmentSilhouette.THREE_PIECE_KAMEEZ, NecklineStyle.ROUND, SleeveStyle.SHORT, HemStyle.CURVED, PatternStyle.FLORAL_BOTANICAL, DetailStyle.BOW_ACCENT, 0xFFFAD0B4, "Peach", desc = "Artisanal block-print cotton salwar kameez."),
                VariationSpec("Pearl White Organza 3-Piece", GarmentSilhouette.THREE_PIECE_KAMEEZ, NecklineStyle.SQUARE, SleeveStyle.PUFF_LONG, HemStyle.STRAIGHT, PatternStyle.EMBROIDERY_TRIM, DetailStyle.RUFFLE_TRIM, 0xFFF8F4F0, "Pearl", desc = "Scallop organza dupatta paired with crisp kameez."),
                VariationSpec("Plum Monochrome Blazer 3-Piece", GarmentSilhouette.THREE_PIECE_SUIT, NecklineStyle.SHIRT_LAPEL, SleeveStyle.LONG_CUFF, HemStyle.BELTED, PatternStyle.SOLID, DetailStyle.BELT_SASH, 0xFF7B2850, "Plum", desc = "Belted blazer, fitted shell & wide trousers."),
                VariationSpec("Mustard Festive Chanderi 3-Piece", GarmentSilhouette.THREE_PIECE_KAMEEZ, NecklineStyle.V_NECK, SleeveStyle.THREE_QUARTER, HemStyle.STRAIGHT, PatternStyle.EMBROIDERY_TRIM, DetailStyle.PEARL_BUTTONS, 0xFFE8BE68, "Marigold", desc = "Golden Chanderi weave three-piece for daytime events."),
                VariationSpec("Dusty Rose Georgette 3-Piece", GarmentSilhouette.THREE_PIECE_KAMEEZ, NecklineStyle.ROUND, SleeveStyle.BELL, HemStyle.CURVED, PatternStyle.POLKA_DOTS, DetailStyle.BOW_ACCENT, 0xFFE4A5BA, "Dusty Rose", desc = "Soft polka-embroidered georgette set."),
                VariationSpec("Cream Tweed 3-Piece Co-ord", GarmentSilhouette.THREE_PIECE_SUIT, NecklineStyle.ROUND, SleeveStyle.LONG_CUFF, HemStyle.CROPPED, PatternStyle.GINGHAM_PLAID, DetailStyle.PEARL_BUTTONS, 0xFFF0E4D4, "Cream Tweed", desc = "Cropped tweed jacket, camisole & matching skirt/pants."),
                VariationSpec("Teal Bandhani Inspired 3-Piece", GarmentSilhouette.THREE_PIECE_KAMEEZ, NecklineStyle.MANDARIN_COLLAR, SleeveStyle.THREE_QUARTER, HemStyle.STRAIGHT, PatternStyle.POLKA_DOTS, DetailStyle.PEARL_BUTTONS, 0xFF3E8E8E, "Teal", desc = "Heritage dotted pattern with crisp dupatta."),
                VariationSpec("Buttercream Lawn 3-Piece", GarmentSilhouette.THREE_PIECE_KAMEEZ, NecklineStyle.V_NECK, SleeveStyle.THREE_QUARTER, HemStyle.STRAIGHT, PatternStyle.FLORAL_BOTANICAL, DetailStyle.LACE_UP, 0xFFFDF0B8, "Buttercream", season = "Summer", desc = "Featherlight summer lawn printed set."),
                VariationSpec("Color-Block Modern 3-Piece", GarmentSilhouette.THREE_PIECE_KAMEEZ, NecklineStyle.BOAT, SleeveStyle.LONG_CUFF, HemStyle.STRAIGHT, PatternStyle.COLOR_BLOCK, DetailStyle.PLEAT_FOLDS, 0xFFD99BB6, "Mauve Block", desc = "Contemporary panelled kurta with solid trousers."),
                VariationSpec("Navy Classic Tailored 3-Piece", GarmentSilhouette.THREE_PIECE_SUIT, NecklineStyle.SHIRT_LAPEL, SleeveStyle.LONG_CUFF, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.BUTTON_PLACKET, 0xFF2B3A55, "Navy", desc = "Formal three-piece tailored trouser suit."),
                VariationSpec("Sage Pleated Anarkali 3-Piece", GarmentSilhouette.THREE_PIECE_KAMEEZ, NecklineStyle.SWEETHEART, SleeveStyle.LONG_CUFF, HemStyle.MAXI_SWEEP, PatternStyle.EMBROIDERY_TRIM, DetailStyle.PLEAT_FOLDS, 0xFFA3D4BC, "Sage", desc = "Flared embroidered three-piece ensemble."),
                VariationSpec("Noir Evening Satin 3-Piece", GarmentSilhouette.THREE_PIECE_SUIT, NecklineStyle.SHIRT_LAPEL, SleeveStyle.LONG_CUFF, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.BUCKLE_STRAP, 0xFF23252C, "Noir", desc = "Evening tux jacket, satin cami & wide pants.")
            )
        )

        val jackets = mapVariations(
            "jacket", "Jackets", OutfitSlot.UPPER,
            listOf(
                VariationSpec("Tailored Blush Blazer", GarmentSilhouette.JACKET_BLAZER, NecklineStyle.SHIRT_LAPEL, SleeveStyle.LONG_CUFF, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.BUTTON_PLACKET, 0xFFF4B6C2, "Blush Pink", desc = "Sharp notched-lapel single-button blazer."),
                VariationSpec("Double-Breasted Cream Blazer", GarmentSilhouette.JACKET_BLAZER, NecklineStyle.SHIRT_LAPEL, SleeveStyle.LONG_CUFF, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.DOUBLE_BREASTED, 0xFFF5ECE0, "Cream", desc = "Structured double-breasted polished blazer."),
                VariationSpec("Classic Indigo Denim Jacket", GarmentSilhouette.JACKET_DENIM, NecklineStyle.POINTED_COLLAR, SleeveStyle.LONG_CUFF, HemStyle.CROPPED, PatternStyle.SOLID, DetailStyle.DENIM_STITCH, 0xFF5D7EA3, "Denim", desc = "Timeless chest-pocket denim trucker jacket."),
                VariationSpec("Belted Trench Coat", GarmentSilhouette.JACKET_TRENCH, NecklineStyle.SHIRT_LAPEL, SleeveStyle.LONG_CUFF, HemStyle.BELTED, PatternStyle.SOLID, DetailStyle.BELT_SASH, 0xFFD9C2A3, "Camel", desc = "Mid-length double-breasted belted trench."),
                VariationSpec("Cropped Moto Biker Jacket", GarmentSilhouette.JACKET_CROPPED, NecklineStyle.SHIRT_LAPEL, SleeveStyle.LONG_CUFF, HemStyle.CROPPED, PatternStyle.SOLID, DetailStyle.ZIPPER_FRONT, 0xFF282B32, "Onyx", desc = "Asymmetric silver-zip cropped biker jacket."),
                VariationSpec("Tweed Pearl Bouclé Jacket", GarmentSilhouette.JACKET_CROPPED, NecklineStyle.ROUND, SleeveStyle.LONG_CUFF, HemStyle.CROPPED, PatternStyle.GINGHAM_PLAID, DetailStyle.PEARL_BUTTONS, 0xFFF8EFF2, "Pearl Tweed", desc = "Collarless textured tweed jacket with pearl trim."),
                VariationSpec("Pastel Mint Utility Jacket", GarmentSilhouette.JACKET_DENIM, NecklineStyle.MANDARIN_COLLAR, SleeveStyle.LONG_CUFF, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.CHEST_POCKETS, 0xFFA3D4BC, "Sage Mint", desc = "Four-pocket zip & snap cotton field jacket."),
                VariationSpec("Pinstripe Boyfriend Blazer", GarmentSilhouette.JACKET_BLAZER, NecklineStyle.SHIRT_LAPEL, SleeveStyle.LONG_CUFF, HemStyle.STRAIGHT, PatternStyle.VERTICAL_STRIPES, DetailStyle.CHEST_POCKETS, 0xFF474E5E, "Slate Stripe", desc = "Relaxed oversized pinstripe office blazer."),
                VariationSpec("Satin Bomber Zip Jacket", GarmentSilhouette.JACKET_CROPPED, NecklineStyle.ROUND, SleeveStyle.LONG_CUFF, HemStyle.RIBBED_TRIM, PatternStyle.COLOR_BLOCK, DetailStyle.ZIPPER_FRONT, 0xFFE3A6BA, "Rose Bomber", desc = "Sporty ribbed-cuff pastel bomber jacket."),
                VariationSpec("Floral Quilted Cottage Jacket", GarmentSilhouette.JACKET_CROPPED, NecklineStyle.ROUND, SleeveStyle.THREE_QUARTER, HemStyle.CURVED, PatternStyle.FLORAL_BOTANICAL, DetailStyle.BOW_ACCENT, 0xFFFDE6DC, "Blossom Quilt", desc = "Reversible-style floral quilted tie jacket."),
                VariationSpec("Powder Blue Corduroy Jacket", GarmentSilhouette.JACKET_DENIM, NecklineStyle.POINTED_COLLAR, SleeveStyle.LONG_CUFF, HemStyle.STRAIGHT, PatternStyle.RIBBED_KNIT, DetailStyle.CHEST_POCKETS, 0xFFA4CBE8, "Powder Blue", desc = "Cozy ribbed corduroy button jacket."),
                VariationSpec("Plum Longline Duster Trench", GarmentSilhouette.JACKET_TRENCH, NecklineStyle.SHIRT_LAPEL, SleeveStyle.LONG_CUFF, HemStyle.BELTED, PatternStyle.SOLID, DetailStyle.DOUBLE_BREASTED, 0xFF7B2850, "Plum", desc = "Draped duster trench coat with sash belt."),
                VariationSpec("White Crisp Summer Blazer", GarmentSilhouette.JACKET_BLAZER, NecklineStyle.SHIRT_LAPEL, SleeveStyle.THREE_QUARTER, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.CLEAN_MINIMAL, 0xFFFFFFFF, "Crisp White", desc = "Scrunched 3/4 sleeve lightweight summer blazer."),
                VariationSpec("Embroidered Denim Cropped Jacket", GarmentSilhouette.JACKET_DENIM, NecklineStyle.POINTED_COLLAR, SleeveStyle.LONG_CUFF, HemStyle.CROPPED, PatternStyle.EMBROIDERY_TRIM, DetailStyle.DENIM_STITCH, 0xFF7EA6CC, "Sky Wash", desc = "Botanical stitched denim jacket."),
                VariationSpec("Checkered Wool Shacket", GarmentSilhouette.JACKET_DENIM, NecklineStyle.POINTED_COLLAR, SleeveStyle.LONG_CUFF, HemStyle.CURVED, PatternStyle.GINGHAM_PLAID, DetailStyle.CHEST_POCKETS, 0xFFD9B4A6, "Rose Check", season = "Winter", desc = "Cozy shirt-jacket hybrid for brisk mornings."),
                VariationSpec("Tailored Sleeveless Vest Blazer", GarmentSilhouette.JACKET_BLAZER, NecklineStyle.SHIRT_LAPEL, SleeveStyle.SLEEVELESS, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.BUTTON_PLACKET, 0xFFEADBC0, "Champagne", desc = "Longline sleeveless waistcoat blazer."),
                VariationSpec("Lavender Suede Cropped Jacket", GarmentSilhouette.JACKET_CROPPED, NecklineStyle.POINTED_COLLAR, SleeveStyle.LONG_CUFF, HemStyle.CROPPED, PatternStyle.SOLID, DetailStyle.ZIPPER_FRONT, 0xFFCDB4F6, "Lavender", desc = "Soft suede-finish moto silhouette."),
                VariationSpec("Cape-Sleeve Evening Jacket", GarmentSilhouette.JACKET_BLAZER, NecklineStyle.ROUND, SleeveStyle.CAP, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.PEARL_BUTTONS, 0xFF3E1F2E, "Berry Noir", desc = "Draped split-sleeve dress jacket."),
                VariationSpec("Olive Safari Belted Jacket", GarmentSilhouette.JACKET_TRENCH, NecklineStyle.POINTED_COLLAR, SleeveStyle.LONG_CUFF, HemStyle.BELTED, PatternStyle.SOLID, DetailStyle.BUCKLE_STRAP, 0xFF7E967E, "Olive", desc = "Utility safari jacket with buckled belt."),
                VariationSpec("Two-Tone Collegiate Jacket", GarmentSilhouette.JACKET_CROPPED, NecklineStyle.ROUND, SleeveStyle.LONG_CUFF, HemStyle.RIBBED_TRIM, PatternStyle.COLOR_BLOCK, DetailStyle.BUTTON_PLACKET, 0xFF394867, "Varsity Navy", desc = "Contrast-sleeve varsity snap jacket.")
            )
        )

        val cardigans = mapVariations(
            "cardigan", "Cardigans", OutfitSlot.UPPER,
            listOf(
                VariationSpec("Blush Pearl-Button Cardigan", GarmentSilhouette.CARDIGAN_OPEN, NecklineStyle.V_NECK, SleeveStyle.LONG_CUFF, HemStyle.RIBBED_TRIM, PatternStyle.RIBBED_KNIT, DetailStyle.PEARL_BUTTONS, 0xFFF4B6C2, "Blush Pink", desc = "Soft cozy knit cardigan with luminous pearl buttons."),
                VariationSpec("Cream Chunky Cable Cardigan", GarmentSilhouette.CARDIGAN_OPEN, NecklineStyle.V_NECK, SleeveStyle.BALLOON, HemStyle.RIBBED_TRIM, PatternStyle.RIBBED_KNIT, DetailStyle.BUTTON_PLACKET, 0xFFF7EFE4, "Cream", desc = "Textured chunky knit with tortoiseshell buttons."),
                VariationSpec("Belted Longline Waterfall Cardigan", GarmentSilhouette.CARDIGAN_BELTED, NecklineStyle.WRAP_V, SleeveStyle.LONG_CUFF, HemStyle.BELTED, PatternStyle.SOLID, DetailStyle.BELT_SASH, 0xFFCDB4F6, "Lavender", desc = "Draped longline layer cinched with matching belt."),
                VariationSpec("Cropped Argyle Plaid Cardigan", GarmentSilhouette.CARDIGAN_OPEN, NecklineStyle.V_NECK, SleeveStyle.LONG_CUFF, HemStyle.CROPPED, PatternStyle.GINGHAM_PLAID, DetailStyle.BUTTON_PLACKET, 0xFFA4CBE8, "Powder Check", desc = "Preppy cropped check knit cardigan."),
                VariationSpec("Embroidered Daisy Knit Cardigan", GarmentSilhouette.CARDIGAN_OPEN, NecklineStyle.ROUND, SleeveStyle.PUFF_LONG, HemStyle.RIBBED_TRIM, PatternStyle.FLORAL_BOTANICAL, DetailStyle.PEARL_BUTTONS, 0xFFB8E6D1, "Mint Daisy", desc = "Sweet floral-dotted pastel knit cardigan."),
                VariationSpec("Open-Front Pocket Duster Cardigan", GarmentSilhouette.CARDIGAN_BELTED, NecklineStyle.SHIRT_LAPEL, SleeveStyle.LONG_CUFF, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.CHEST_POCKETS, 0xFFE6D5C3, "Oatmeal", desc = "Effortless pocketed long cardigan."),
                VariationSpec("Breton Striped Crew Cardigan", GarmentSilhouette.CARDIGAN_OPEN, NecklineStyle.ROUND, SleeveStyle.LONG_CUFF, HemStyle.RIBBED_TRIM, PatternStyle.HORIZONTAL_STRIPES, DetailStyle.PEARL_BUTTONS, 0xFF394867, "Navy Stripe", desc = "Classic Parisian striped round-neck cardigan."),
                VariationSpec("Wrap Ballet Tie Cardigan", GarmentSilhouette.CARDIGAN_BELTED, NecklineStyle.WRAP_V, SleeveStyle.LONG_CUFF, HemStyle.TIED_WAIST, PatternStyle.RIBBED_KNIT, DetailStyle.BOW_ACCENT, 0xFFFAD2E1, "Ballet", desc = "Delicate cross-front knit tie cardigan."),
                VariationSpec("Color-Block Contrast Trim Cardigan", GarmentSilhouette.CARDIGAN_OPEN, NecklineStyle.V_NECK, SleeveStyle.LONG_CUFF, HemStyle.RIBBED_TRIM, PatternStyle.COLOR_BLOCK, DetailStyle.CHEST_POCKETS, 0xFFF5ECEE, "Ivory Trim", desc = "Contrast-placket heritage knit cardigan."),
                VariationSpec("Short-Sleeve Puff Knit Cardigan", GarmentSilhouette.CARDIGAN_OPEN, NecklineStyle.ROUND, SleeveStyle.PUFF_SHORT, HemStyle.CROPPED, PatternStyle.RIBBED_KNIT, DetailStyle.PEARL_BUTTONS, 0xFFFDF0B8, "Buttercream", desc = "Spring cropped cardigan worn solo or layered."),
                VariationSpec("Scallop-Edge Rose Cardigan", GarmentSilhouette.CARDIGAN_OPEN, NecklineStyle.ROUND, SleeveStyle.THREE_QUARTER, HemStyle.CURVED, PatternStyle.EMBROIDERY_TRIM, DetailStyle.PEARL_BUTTONS, 0xFFE5A4B8, "Rose", desc = "Delicate scalloped placket and cuff details."),
                VariationSpec("Polka Jacquard Cozy Cardigan", GarmentSilhouette.CARDIGAN_OPEN, NecklineStyle.V_NECK, SleeveStyle.BALLOON, HemStyle.RIBBED_TRIM, PatternStyle.POLKA_DOTS, DetailStyle.BUTTON_PLACKET, 0xFF474E5E, "Slate Dot", desc = "Soft textured dot-weave cardigan."),
                VariationSpec("Zip-Up Ribbed Collared Cardigan", GarmentSilhouette.CARDIGAN_OPEN, NecklineStyle.POINTED_COLLAR, SleeveStyle.LONG_CUFF, HemStyle.CROPPED, PatternStyle.RIBBED_KNIT, DetailStyle.ZIPPER_FRONT, 0xFFA3D4BC, "Sage", desc = "Modern two-way zip collar knit."),
                VariationSpec("Shawl-Collar Belted Cardigan", GarmentSilhouette.CARDIGAN_BELTED, NecklineStyle.SHIRT_LAPEL, SleeveStyle.LONG_CUFF, HemStyle.BELTED, PatternStyle.RIBBED_KNIT, DetailStyle.BELT_SASH, 0xFF7E5F51, "Cocoa", season = "Winter", desc = "Cozy shawl-collar winter wrap cardigan."),
                VariationSpec("Sleeveless Knit Vest Cardigan", GarmentSilhouette.CARDIGAN_OPEN, NecklineStyle.V_NECK, SleeveStyle.SLEEVELESS, HemStyle.RIBBED_TRIM, PatternStyle.RIBBED_KNIT, DetailStyle.BUTTON_PLACKET, 0xFFD9C3F7, "Wisteria", desc = "Layerable button-front sweater vest."),
                VariationSpec("Kimono-Sleeve Drape Cardigan", GarmentSilhouette.CARDIGAN_BELTED, NecklineStyle.BOAT, SleeveStyle.KIMONO, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.CLEAN_MINIMAL, 0xFFEADBC0, "Champagne", desc = "Relaxed wide-sleeve cover-up cardigan."),
                VariationSpec("Bow-Tie Front Ribbon Cardigan", GarmentSilhouette.CARDIGAN_OPEN, NecklineStyle.ROUND, SleeveStyle.LONG_CUFF, HemStyle.CROPPED, PatternStyle.RIBBED_KNIT, DetailStyle.BOW_ACCENT, 0xFFF4B6C2, "Petal", desc = "Trendy front-ribbon tie closures."),
                VariationSpec("Vertical Ribbed Long Cardigan", GarmentSilhouette.CARDIGAN_BELTED, NecklineStyle.V_NECK, SleeveStyle.LONG_CUFF, HemStyle.MAXI_SWEEP, PatternStyle.VERTICAL_STRIPES, DetailStyle.CHEST_POCKETS, 0xFF7B2850, "Burgundy", desc = "Elongated duster cardigan with side pockets."),
                VariationSpec("Ruffle-Trim Cashmere-Feel Cardigan", GarmentSilhouette.CARDIGAN_OPEN, NecklineStyle.ROUND, SleeveStyle.LONG_CUFF, HemStyle.PEPLUM_FLARE, PatternStyle.SOLID, DetailStyle.RUFFLE_TRIM, 0xFFE9D8FC, "Lilac", desc = "Soft peplum-flare ruffled knit cardigan."),
                VariationSpec("Espresso Essential Fine Cardigan", GarmentSilhouette.CARDIGAN_OPEN, NecklineStyle.V_NECK, SleeveStyle.LONG_CUFF, HemStyle.RIBBED_TRIM, PatternStyle.SOLID, DetailStyle.BUTTON_PLACKET, 0xFF3E2E2B, "Espresso", desc = "Fine-gauge everyday layering cardigan.")
            )
        )

        val sweaters = mapVariations(
            "sweater", "Sweaters", OutfitSlot.UPPER,
            listOf(
                VariationSpec("Blush Cable-Knit Crew Sweater", GarmentSilhouette.SWEATER_CREW, NecklineStyle.ROUND, SleeveStyle.LONG_CUFF, HemStyle.RIBBED_TRIM, PatternStyle.RIBBED_KNIT, DetailStyle.CLEAN_MINIMAL, 0xFFF4B6C2, "Blush Pink", desc = "Classic warm textured crew pullover."),
                VariationSpec("Cream Ribbed Turtleneck Sweater", GarmentSilhouette.SWEATER_TURTLENECK, NecklineStyle.TURTLENECK, SleeveStyle.LONG_CUFF, HemStyle.RIBBED_TRIM, PatternStyle.RIBBED_KNIT, DetailStyle.CLEAN_MINIMAL, 0xFFF7EFE4, "Cream", desc = "Fold-over cozy turtleneck ribbed sweater."),
                VariationSpec("Lavender Oversized Balloon Pullover", GarmentSilhouette.SWEATER_CREW, NecklineStyle.ROUND, SleeveStyle.BALLOON, HemStyle.RIBBED_TRIM, PatternStyle.SOLID, DetailStyle.CLEAN_MINIMAL, 0xFFCDB4F6, "Lavender", desc = "Slouchy balloon-sleeve cozy knit."),
                VariationSpec("Breton Striped Sailor Sweater", GarmentSilhouette.SWEATER_CREW, NecklineStyle.BOAT, SleeveStyle.LONG_CUFF, HemStyle.RIBBED_TRIM, PatternStyle.HORIZONTAL_STRIPES, DetailStyle.PEARL_BUTTONS, 0xFF2D4263, "Navy Stripe", desc = "Shoulder-buttoned striped knit sweater."),
                VariationSpec("V-Neck Preppy Tennis Sweater", GarmentSilhouette.SWEATER_CREW, NecklineStyle.V_NECK, SleeveStyle.LONG_CUFF, HemStyle.RIBBED_TRIM, PatternStyle.COLOR_BLOCK, DetailStyle.CLEAN_MINIMAL, 0xFFFBF8F3, "Cricket Cream", desc = "Contrast-stripe V-neck collegiate knit."),
                VariationSpec("Sage Mock-Neck Half-Zip Sweater", GarmentSilhouette.SWEATER_TURTLENECK, NecklineStyle.TURTLENECK, SleeveStyle.LONG_CUFF, HemStyle.RIBBED_TRIM, PatternStyle.RIBBED_KNIT, DetailStyle.ZIPPER_FRONT, 0xFFA3D4BC, "Sage", desc = "Quarter-zip collared winter pullover."),
                VariationSpec("Floral Embroidered Cloud Sweater", GarmentSilhouette.SWEATER_CREW, NecklineStyle.ROUND, SleeveStyle.PUFF_LONG, HemStyle.CROPPED, PatternStyle.FLORAL_BOTANICAL, DetailStyle.CLEAN_MINIMAL, 0xFFF9D8E6, "Rose Cloud", desc = "Hand-stitch look botanical knit pullover."),
                VariationSpec("Argyle Plaid Knit Vest Sweater", GarmentSilhouette.SWEATER_CREW, NecklineStyle.V_NECK, SleeveStyle.SLEEVELESS, HemStyle.RIBBED_TRIM, PatternStyle.GINGHAM_PLAID, DetailStyle.CLEAN_MINIMAL, 0xFFA4CBE8, "Sky Argyle", desc = "Sleeveless preppy sweater vest for shirts."),
                VariationSpec("Pearl-Cuff Boat-Neck Sweater", GarmentSilhouette.SWEATER_CREW, NecklineStyle.BOAT, SleeveStyle.LONG_CUFF, HemStyle.RIBBED_TRIM, PatternStyle.SOLID, DetailStyle.PEARL_BUTTONS, 0xFFEADBC0, "Champagne", desc = "Refined boat-neck knit with pearl wrist accents."),
                VariationSpec("Cropped Polka Chenille Sweater", GarmentSilhouette.SWEATER_CREW, NecklineStyle.ROUND, SleeveStyle.BALLOON, HemStyle.CROPPED, PatternStyle.POLKA_DOTS, DetailStyle.CLEAN_MINIMAL, 0xFFE3A6BA, "Mauve Dot", desc = "Plush polka-textured cropped knit."),
                VariationSpec("Ruffle-Shoulder Ribbed Sweater", GarmentSilhouette.SWEATER_CREW, NecklineStyle.ROUND, SleeveStyle.LONG_CUFF, HemStyle.RIBBED_TRIM, PatternStyle.RIBBED_KNIT, DetailStyle.RUFFLE_TRIM, 0xFFFFFFFF, "Snow White", desc = "Subtle shoulder ruffle over fine-rib knit."),
                VariationSpec("Color-Block Cozy Tunic Sweater", GarmentSilhouette.SWEATER_CREW, NecklineStyle.TURTLENECK, SleeveStyle.LONG_CUFF, HemStyle.CURVED, PatternStyle.COLOR_BLOCK, DetailStyle.CLEAN_MINIMAL, 0xFFD99BB6, "Rose & Oat", desc = "Two-tone longline winter tunic pullover."),
                VariationSpec("Wrap-Front Cashmere Sweater", GarmentSilhouette.BLOUSE_WRAP, NecklineStyle.WRAP_V, SleeveStyle.LONG_CUFF, HemStyle.TIED_WAIST, PatternStyle.RIBBED_KNIT, DetailStyle.BELT_SASH, 0xFFD9C3F7, "Wisteria", desc = "Soft ballet-wrap pullover knit."),
                VariationSpec("Polo-Collar Ribbed Sweater", GarmentSilhouette.SWEATER_CREW, NecklineStyle.POINTED_COLLAR, SleeveStyle.LONG_CUFF, HemStyle.RIBBED_TRIM, PatternStyle.RIBBED_KNIT, DetailStyle.BUTTON_PLACKET, 0xFF7B2850, "Berry", desc = "Open-collar knitted polo sweater."),
                VariationSpec("Square-Neck Fitted Knit Top", GarmentSilhouette.SWEATER_CREW, NecklineStyle.SQUARE, SleeveStyle.THREE_QUARTER, HemStyle.STRAIGHT, PatternStyle.RIBBED_KNIT, DetailStyle.CLEAN_MINIMAL, 0xFF282B32, "Charcoal", desc = "Sleek body-skimming ribbed knit pullover."),
                VariationSpec("Buttercream Fisherman Knit", GarmentSilhouette.SWEATER_CREW, NecklineStyle.ROUND, SleeveStyle.LONG_CUFF, HemStyle.RIBBED_TRIM, PatternStyle.VERTICAL_STRIPES, DetailStyle.CLEAN_MINIMAL, 0xFFFDF0B8, "Butter", desc = "Rich vertical fisherman-ribbed pullover."),
                VariationSpec("Bow-Back / Bow-Neck Sweater", GarmentSilhouette.SWEATER_CREW, NecklineStyle.BOW_TIE, SleeveStyle.PUFF_LONG, HemStyle.RIBBED_TRIM, PatternStyle.SOLID, DetailStyle.BOW_ACCENT, 0xFFF5B0CB, "Cherry Pink", desc = "Sweet neck-bow accent knit pullover."),
                VariationSpec("Mint Bell-Sleeve Pullover", GarmentSilhouette.SWEATER_CREW, NecklineStyle.V_NECK, SleeveStyle.BELL, HemStyle.RIBBED_TRIM, PatternStyle.RIBBED_KNIT, DetailStyle.CLEAN_MINIMAL, 0xFFB8E6D1, "Mint", desc = "Flared bell sleeves in breezy spring knit."),
                VariationSpec("Mocha Sleeveless Turtleneck", GarmentSilhouette.SWEATER_TURTLENECK, NecklineStyle.TURTLENECK, SleeveStyle.SLEEVELESS, HemStyle.RIBBED_TRIM, PatternStyle.RIBBED_KNIT, DetailStyle.CLEAN_MINIMAL, 0xFF8C6E63, "Mocha", desc = "Warm sleeveless turtleneck under blazers."),
                VariationSpec("Lace-Up Front Knit Hoodie-Sweater", GarmentSilhouette.SWEATER_CREW, NecklineStyle.V_NECK, SleeveStyle.LONG_CUFF, HemStyle.RIBBED_TRIM, PatternStyle.SOLID, DetailStyle.LACE_UP, 0xFF9EBAD1, "Steel Sky", desc = "Cozy knit pullover with laced neckline.")
            )
        )

        val traditional = mapVariations(
            "trad", "Traditional Clothing", OutfitSlot.UPPER,
            listOf(
                VariationSpec("Blush Jamdani Heritage Saree", GarmentSilhouette.TRADITIONAL_SAREE, NecklineStyle.ROUND, SleeveStyle.SHORT, HemStyle.MAXI_SWEEP, PatternStyle.EMBROIDERY_TRIM, DetailStyle.PLEAT_FOLDS, 0xFFF4B6C2, "Blush Rose", desc = "Handloom-inspired Jamdani saree with pleated drape."),
                VariationSpec("Royal Emerald Katan Silk Saree", GarmentSilhouette.TRADITIONAL_SAREE, NecklineStyle.BOAT, SleeveStyle.THREE_QUARTER, HemStyle.MAXI_SWEEP, PatternStyle.COLOR_BLOCK, DetailStyle.PLEAT_FOLDS, 0xFF2E7D6B, "Emerald Gold", desc = "Rich woven contrast-border festive silk saree."),
                VariationSpec("Ivory & Crimson Pohela Boishakh Saree", GarmentSilhouette.TRADITIONAL_SAREE, NecklineStyle.ROUND, SleeveStyle.SHORT, HemStyle.MAXI_SWEEP, PatternStyle.COLOR_BLOCK, DetailStyle.PLEAT_FOLDS, 0xFFFFF8F0, "Ivory Red", desc = "Classic white saree with vibrant woven border."),
                VariationSpec("Rosewood Anarkali Floor Gown", GarmentSilhouette.TRADITIONAL_ANARKALI, NecklineStyle.SWEETHEART, SleeveStyle.LONG_CUFF, HemStyle.MAXI_SWEEP, PatternStyle.EMBROIDERY_TRIM, DetailStyle.PLEAT_FOLDS, 0xFFA64D69, "Rosewood", desc = "Flared panel Anarkali with intricate yoke embroidery."),
                VariationSpec("Mint Chikankari Long Kurti", GarmentSilhouette.TRADITIONAL_KURTI, NecklineStyle.MANDARIN_COLLAR, SleeveStyle.THREE_QUARTER, HemStyle.STRAIGHT, PatternStyle.EMBROIDERY_TRIM, DetailStyle.PEARL_BUTTONS, 0xFFB8E6D1, "Mint", desc = "Graceful straight embroidered Lucknowi-feel kurti."),
                VariationSpec("Lavender Organza Festive Saree", GarmentSilhouette.TRADITIONAL_SAREE, NecklineStyle.SWEETHEART, SleeveStyle.SLEEVELESS, HemStyle.MAXI_SWEEP, PatternStyle.FLORAL_BOTANICAL, DetailStyle.RUFFLE_TRIM, 0xFFCDB4F6, "Lavender", desc = "Scalloped floral organza saree drape."),
                VariationSpec("Mustard Cotton Handloom Kurti", GarmentSilhouette.TRADITIONAL_KURTI, NecklineStyle.V_NECK, SleeveStyle.THREE_QUARTER, HemStyle.CURVED, PatternStyle.VERTICAL_STRIPES, DetailStyle.BOW_ACCENT, 0xFFE8BE68, "Marigold", desc = "Everyday handloom striped kurta."),
                VariationSpec("Pastel Peach Angrakha Anarkali", GarmentSilhouette.TRADITIONAL_ANARKALI, NecklineStyle.WRAP_V, SleeveStyle.BELL, HemStyle.MAXI_SWEEP, PatternStyle.FLORAL_BOTANICAL, DetailStyle.BOW_ACCENT, 0xFFFAD0B4, "Peach", desc = "Side-tied Angrakha flared silhouette with tassels."),
                VariationSpec("Midnight Velvet Embroidered Kurti", GarmentSilhouette.TRADITIONAL_KURTI, NecklineStyle.BOAT, SleeveStyle.LONG_CUFF, HemStyle.STRAIGHT, PatternStyle.EMBROIDERY_TRIM, DetailStyle.PEARL_BUTTONS, 0xFF2B3A55, "Midnight", season = "Winter", desc = "Rich winter velvet kurta with neckline motif."),
                VariationSpec("Cream Silk Lehenga-Choli Set", GarmentSilhouette.TRADITIONAL_ANARKALI, NecklineStyle.SQUARE, SleeveStyle.SHORT, HemStyle.MAXI_SWEEP, PatternStyle.EMBROIDERY_TRIM, DetailStyle.RUFFLE_TRIM, 0xFFF7EFE2, "Cream Gold", desc = "Full flared festive skirt & tailored choli."),
                VariationSpec("Powder Blue Floral Muslin Saree", GarmentSilhouette.TRADITIONAL_SAREE, NecklineStyle.BOAT, SleeveStyle.SHORT, HemStyle.MAXI_SWEEP, PatternStyle.FLORAL_BOTANICAL, DetailStyle.PLEAT_FOLDS, 0xFFA4CBE8, "Powder Blue", desc = "Sheer ethereal muslin drape with botanical border."),
                VariationSpec("Wine Zardozi Anarkali Suit", GarmentSilhouette.TRADITIONAL_ANARKALI, NecklineStyle.ROUND, SleeveStyle.LONG_CUFF, HemStyle.MAXI_SWEEP, PatternStyle.SOLID, DetailStyle.PLEAT_FOLDS, 0xFF7B2850, "Plum Wine", desc = "Regal wedding Anarkali with pleated flare."),
                VariationSpec("White Pearl-Neckline Tunic Kurti", GarmentSilhouette.TRADITIONAL_KURTI, NecklineStyle.MANDARIN_COLLAR, SleeveStyle.PUFF_LONG, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.PEARL_BUTTONS, 0xFFFFFFFF, "Pearl White", desc = "Clean festive white kurta with pearl buttons."),
                VariationSpec("Coral Tie-Waist Traditional Kurti", GarmentSilhouette.TRADITIONAL_KURTI, NecklineStyle.V_NECK, SleeveStyle.THREE_QUARTER, HemStyle.BELTED, PatternStyle.POLKA_DOTS, DetailStyle.BELT_SASH, 0xFFF497A6, "Coral", desc = "Playful dotted kurta cinched with fabric belt."),
                VariationSpec("Teal Bandhej Heritage Saree", GarmentSilhouette.TRADITIONAL_SAREE, NecklineStyle.ROUND, SleeveStyle.SHORT, HemStyle.MAXI_SWEEP, PatternStyle.POLKA_DOTS, DetailStyle.PLEAT_FOLDS, 0xFF2E7D7B, "Teal", desc = "Traditional spotted silk drape with pleated pallu."),
                VariationSpec("Sage Tiered Festive Anarkali", GarmentSilhouette.TRADITIONAL_ANARKALI, NecklineStyle.V_NECK, SleeveStyle.THREE_QUARTER, HemStyle.MAXI_SWEEP, PatternStyle.SOLID, DetailStyle.RUFFLE_TRIM, 0xFFA3D4BC, "Sage", desc = "Tiered flare festive gown for Mehndi & celebrations."),
                VariationSpec("Gingham Heritage Cotton Kurti", GarmentSilhouette.TRADITIONAL_KURTI, NecklineStyle.PETER_PAN_COLLAR, SleeveStyle.SHORT, HemStyle.CURVED, PatternStyle.GINGHAM_PLAID, DetailStyle.BUTTON_PLACKET, 0xFFF4B6C2, "Rose Check", desc = "Breezy fusion gingham daily kurti."),
                VariationSpec("Champagne Tissue Silk Saree", GarmentSilhouette.TRADITIONAL_SAREE, NecklineStyle.SWEETHEART, SleeveStyle.SLEEVELESS, HemStyle.MAXI_SWEEP, PatternStyle.SOLID, DetailStyle.PLEAT_FOLDS, 0xFFEADBC0, "Champagne", desc = "Luminous gold-sheen evening saree."),
                VariationSpec("Orchid Asymmetric Hem Kurti", GarmentSilhouette.TRADITIONAL_KURTI, NecklineStyle.BOAT, SleeveStyle.KIMONO, HemStyle.CURVED, PatternStyle.COLOR_BLOCK, DetailStyle.CLEAN_MINIMAL, 0xFFD99BB6, "Orchid", desc = "Contemporary fusion kurti with wide sleeves."),
                VariationSpec("Buttercream Phulkari Anarkali", GarmentSilhouette.TRADITIONAL_ANARKALI, NecklineStyle.ROUND, SleeveStyle.LONG_CUFF, HemStyle.MAXI_SWEEP, PatternStyle.FLORAL_BOTANICAL, DetailStyle.BOW_ACCENT, 0xFFFDF0B8, "Butter", desc = "Bright floral-embroidered festive Anarkali.")
            )
        )

        val shoes = mapVariations(
            "shoe", "Shoes", OutfitSlot.SHOES,
            listOf(
                VariationSpec("Cloud White Platform Sneakers", GarmentSilhouette.SHOE_SNEAKER, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.LACE_UP, 0xFFF0F2F5, "Cloud White", desc = "Minimalist cushioned lace-up platform sneakers."),
                VariationSpec("Nude Block-Heel Sandals", GarmentSilhouette.SHOE_SANDAL, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.BUCKLE_STRAP, 0xFFE3C2AF, "Nude", desc = "Strappy ankle-buckle block-heel sandals."),
                VariationSpec("Blush Satin Stiletto Pumps", GarmentSilhouette.SHOE_HEEL, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.CLEAN_MINIMAL, 0xFFF4B6C2, "Blush Pink", desc = "Classic pointed-toe evening stiletto pumps."),
                VariationSpec("Penny Horsebit Leather Loafers", GarmentSilhouette.SHOE_LOAFER, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.BUCKLE_STRAP, 0xFF4A342E, "Espresso", desc = "Polished structured loafers with metal bar."),
                VariationSpec("Chelsea Ankle Boots", GarmentSilhouette.SHOE_BOOT, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.CLEAN_MINIMAL, 0xFF282B32, "Noir", season = "Winter", desc = "Sleek mid-heel ankle boots with elastic gusset."),
                VariationSpec("Bow Ballet Flats", GarmentSilhouette.SHOE_FLAT, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.BOW_ACCENT, 0xFFFAD2E1, "Ballet Rose", desc = "Soft round-toe ballet flats with dainty bow."),
                VariationSpec("Retro Color-Block Trainers", GarmentSilhouette.SHOE_SNEAKER, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.COLOR_BLOCK, DetailStyle.LACE_UP, 0xFFCDB4F6, "Lilac Mix", desc = "Chunky retro color-blocked walking sneakers."),
                VariationSpec("Mary Jane Pearl-Strap Heels", GarmentSilhouette.SHOE_HEEL, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.PEARL_BUTTONS, 0xFFF8F4F0, "Ivory", desc = "Vintage block-heel Mary Janes with ankle strap."),
                VariationSpec("Lace-Up Combat Boots", GarmentSilhouette.SHOE_BOOT, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.LACE_UP, 0xFF3A353D, "Charcoal", season = "Winter", desc = "Lug-sole lace-up ankle boots."),
                VariationSpec("Strappy Metallic Evening Heels", GarmentSilhouette.SHOE_SANDAL, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.BUCKLE_STRAP, 0xFFEADBC0, "Champagne", desc = "Delicate multi-strap festive heeled sandals."),
                VariationSpec("Tassel Suede Loafers", GarmentSilhouette.SHOE_LOAFER, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.BOW_ACCENT, 0xFFCFA77E, "Camel", desc = "Soft suede loafers with front tassel detail."),
                VariationSpec("Pearl-Embellished Bridal Mules", GarmentSilhouette.SHOE_FLAT, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.EMBROIDERY_TRIM, DetailStyle.PEARL_BUTTONS, 0xFFFFF8F2, "Pearl", desc = "Pointed traditional mojari / bridal flats."),
                VariationSpec("Pastel Mint Canvas Sneakers", GarmentSilhouette.SHOE_SNEAKER, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.LACE_UP, 0xFFB8E6D1, "Mint", desc = "Lightweight everyday campus sneakers."),
                VariationSpec("Kitten-Heel Slingback Pumps", GarmentSilhouette.SHOE_HEEL, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.BUCKLE_STRAP, 0xFF7B2850, "Wine Berry", desc = "Chic low-heel slingback office pumps."),
                VariationSpec("Espadrille Wedge Sandals", GarmentSilhouette.SHOE_SANDAL, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.RIBBED_KNIT, DetailStyle.BOW_ACCENT, 0xFFF9D5B8, "Sandstone", season = "Summer", desc = "Woven wedge summer sandals with ankle ribbon."),
                VariationSpec("Chunky Lug-Sole Loafers", GarmentSilhouette.SHOE_LOAFER, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.CLEAN_MINIMAL, 0xFF1F242D, "Ink Black", desc = "Modern thick-soled preppy loafers."),
                VariationSpec("Knee-High Riding Boots", GarmentSilhouette.SHOE_BOOT, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.BUCKLE_STRAP, 0xFF6B4C3E, "Chestnut", season = "Winter", desc = "Classic tall boots with ankle strap hardware."),
                VariationSpec("Polka Bow Peep-Toe Flats", GarmentSilhouette.SHOE_FLAT, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.POLKA_DOTS, DetailStyle.BOW_ACCENT, 0xFFA4CBE8, "Sky Dot", desc = "Playful dotted flats with bow accent."),
                VariationSpec("Floral Embroidered Jutti Flats", GarmentSilhouette.SHOE_FLAT, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.FLORAL_BOTANICAL, DetailStyle.CLEAN_MINIMAL, 0xFFE4A5BA, "Dusty Rose", desc = "Artisanal ethnic embroidered flat footwear."),
                VariationSpec("Suede Block-Heel Ankle Booties", GarmentSilhouette.SHOE_BOOT, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.ZIPPER_FRONT, 0xFFD9C7B8, "Latte", desc = "Sleek side-zipper suede booties.")
            )
        )

        val hijabsAndScarves = mapVariations(
            "scarf", "Hijabs & Scarves", OutfitSlot.ACCESSORY,
            listOf(
                VariationSpec("Dusty Rose Chiffon Hijab", GarmentSilhouette.HIJAB_DRAPE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CURVED, PatternStyle.SOLID, DetailStyle.CLEAN_MINIMAL, 0xFFE4A5BA, "Dusty Rose", desc = "Lightweight georgette-chiffon flowing wrap."),
                VariationSpec("Pearl Silk-Modal Hijab", GarmentSilhouette.HIJAB_DRAPE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CURVED, PatternStyle.SOLID, DetailStyle.CLEAN_MINIMAL, 0xFFF3ECE8, "Pearl", desc = "Soft satin-sheen everyday hijab."),
                VariationSpec("Blossom Printed Silk Scarf", GarmentSilhouette.SCARF_NECK, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CURVED, PatternStyle.FLORAL_BOTANICAL, DetailStyle.CLEAN_MINIMAL, 0xFFF6BCD0, "Blush Flora", desc = "Square botanical silk neck or bag scarf."),
                VariationSpec("Sage Pleated Crinkle Hijab", GarmentSilhouette.HIJAB_DRAPE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CURVED, PatternStyle.RIBBED_KNIT, DetailStyle.PLEAT_FOLDS, 0xFFA3D4BC, "Sage", desc = "No-iron textured crinkle wrap."),
                VariationSpec("Lavender Satin Square Scarf", GarmentSilhouette.SCARF_NECK, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.POLKA_DOTS, DetailStyle.CLEAN_MINIMAL, 0xFFCDB4F6, "Lavender", desc = "Silky dotted accent scarf."),
                VariationSpec("Cashmere Plaid Winter Scarf", GarmentSilhouette.SCARF_NECK, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.GINGHAM_PLAID, DetailStyle.RUFFLE_TRIM, 0xFFE6D5C3, "Oat Check", season = "Winter", desc = "Cozy fringed check winter scarf."),
                VariationSpec("Midnight Lace-Trim Hijab", GarmentSilhouette.HIJAB_DRAPE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CURVED, PatternStyle.EMBROIDERY_TRIM, DetailStyle.RUFFLE_TRIM, 0xFF2D4263, "Midnight", desc = "Evening chiffon wrap with delicate edge trim."),
                VariationSpec("Champagne Shimmer Hijab", GarmentSilhouette.HIJAB_DRAPE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CURVED, PatternStyle.SOLID, DetailStyle.CLEAN_MINIMAL, 0xFFEADBC0, "Champagne", desc = "Festive metallic-sheen chiffon drape."),
                VariationSpec("Breton Striped Neck Tie Scarf", GarmentSilhouette.SCARF_NECK, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CURVED, PatternStyle.HORIZONTAL_STRIPES, DetailStyle.CLEAN_MINIMAL, 0xFFA4CBE8, "Sky Stripe", desc = "Crisp nautical ribbon scarf."),
                VariationSpec("Berry Ombre Modal Hijab", GarmentSilhouette.HIJAB_DRAPE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CURVED, PatternStyle.COLOR_BLOCK, DetailStyle.CLEAN_MINIMAL, 0xFFA64D69, "Berry", desc = "Rich gradient-toned modal wrap.")
            )
        )

        val bagsAndAccessories = mapVariations(
            "bag", "Bags & Accessories", OutfitSlot.ACCESSORY,
            listOf(
                VariationSpec("Cream Structured Work Tote", GarmentSilhouette.BAG_TOTE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.BUCKLE_STRAP, 0xFFF0DEC2, "Cream", desc = "Spacious structured tote bag for laptop & books."),
                VariationSpec("Quilted Mauve Crossbody Bag", GarmentSilhouette.BAG_CROSSBODY, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.GINGHAM_PLAID, DetailStyle.PEARL_BUTTONS, 0xFFD99BB6, "Mauve", desc = "Chain-strap quilted shoulder & crossbody bag."),
                VariationSpec("Blush Satin Ribbon Tote", GarmentSilhouette.BAG_TOTE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.BOW_ACCENT, 0xFFF4B6C2, "Blush Pink", desc = "Feminine everyday tote with ribbon tie accent."),
                VariationSpec("Espresso Saddle Crossbody", GarmentSilhouette.BAG_CROSSBODY, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CURVED, PatternStyle.SOLID, DetailStyle.BUCKLE_STRAP, 0xFF5D4037, "Espresso", desc = "Curved flap saddle bag with gold clasp."),
                VariationSpec("Floral Woven Market Tote", GarmentSilhouette.BAG_TOTE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.FLORAL_BOTANICAL, DetailStyle.CLEAN_MINIMAL, 0xFFB8E6D1, "Mint Flora", desc = "Light canvas tote with botanical artwork."),
                VariationSpec("Pearl-Chain Mini Evening Bag", GarmentSilhouette.BAG_CROSSBODY, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.STRAIGHT, PatternStyle.SOLID, DetailStyle.PEARL_BUTTONS, 0xFFF8F4F0, "Pearl", desc = "Dainty party pouch with pearl clasp."),
                VariationSpec("Freshwater Pearl Drop Necklace", GarmentSilhouette.JEWELLERY_NECKLACE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CURVED, PatternStyle.SOLID, DetailStyle.PEARL_BUTTONS, 0xFFF2D694, "Pearl Gold", desc = "Delicate gold chain with luminous pearl drops."),
                VariationSpec("Rose-Gold Butterfly Pendant", GarmentSilhouette.JEWELLERY_NECKLACE, NecklineStyle.NONE, SleeveStyle.NONE, HemStyle.CURVED, PatternStyle.SOLID, DetailStyle.BOW_ACCENT, 0xFFEAB3A0, "Rose Gold", desc = "Signature AURELIA butterfly charm pendant.")
            )
        )

        return shirts + blouses + tshirts + tops + pants + trousers + jeans +
            skirts + dresses + threePiece + jackets + cardigans + sweaters +
            traditional + shoes + hijabsAndScarves + bagsAndAccessories
    }
}
