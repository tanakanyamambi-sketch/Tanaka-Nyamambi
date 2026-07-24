package com.example.data.repository

import com.example.data.model.InteractionAlert
import com.example.data.model.InteractionSeverity
import com.example.data.model.MedicationItem
import com.example.data.remote.RxNavService

class InteractionAnalyzer(private val rxNavService: RxNavService) {

    // Built-in rule engine for common prescription, supplement & OTC interactions
    private val ruleDatabase = listOf(
        // High severity
        Rule(
            keywords1 = listOf("warfarin", "coumadin", "jantoven"),
            keywords2 = listOf("aspirin", "ibuprofen", "advil", "motrin", "naproxen", "aleve", "plavix", "clopidogrel"),
            severity = InteractionSeverity.HIGH,
            description = "Combining blood thinners (e.g. Warfarin) with NSAIDs or Aspirin significantly increases the risk of severe gastrointestinal bleeding and internal hemorrhaging.",
            recommendation = "Consult your prescribing doctor immediately. Do not take over-the-counter NSAIDs without clinical supervision."
        ),
        Rule(
            keywords1 = listOf("st john's wort", "st. john's wort", "hypericum"),
            keywords2 = listOf("sertraline", "fluoxetine", "escitalopram", "citalopram", "paroxetine", "warfarin", "ethinyl", "estrogen", "birth control"),
            severity = InteractionSeverity.HIGH,
            description = "St. John's Wort induces liver enzymes (CYP3A4/P-gp), significantly decreasing blood levels of oral contraceptives, antidepressants, or anticoagulants, or triggering Serotonin Syndrome when mixed with SSRIs.",
            recommendation = "Avoid taking St. John's Wort with prescription antidepressants or blood thinners unless authorized by your physician."
        ),
        Rule(
            keywords1 = listOf("lisinopril", "losartan", "enalapril", "ramipril", "valsartan"),
            keywords2 = listOf("potassium", "spironolactone", "eplerenone", "triamterene"),
            severity = InteractionSeverity.HIGH,
            description = "ACE inhibitors/ARBs reduce potassium excretion. Combining them with potassium supplements or potassium-sparing diuretics can cause dangerous hyperkalemia (high blood potassium), leading to cardiac arrhythmias.",
            recommendation = "Monitor serum potassium levels closely. Avoid high-dose potassium supplements while on ACE inhibitors/ARBs."
        ),
        Rule(
            keywords1 = listOf("metformin", "glipizide", "insulin"),
            keywords2 = listOf("alcohol", "ethanol", "propranolol"),
            severity = InteractionSeverity.MODERATE,
            description = "Alcohol enhances Metformin's risk of lactic acidosis and can mask or prolong severe hypoglycemia symptoms when taken with diabetes medications.",
            recommendation = "Limit alcohol intake and check blood glucose regularly."
        ),
        Rule(
            keywords1 = listOf("calcium", "calcium carbonate", "antacid"),
            keywords2 = listOf("iron", "ferrous sulfate", "levothyroxine", "synthroid"),
            severity = InteractionSeverity.MODERATE,
            description = "Calcium binds to Iron and Levothyroxine in the stomach, drastically reducing thyroid hormone and iron absorption.",
            recommendation = "Separate calcium supplements and levothyroxine or iron by at least 2 to 4 hours."
        ),
        Rule(
            keywords1 = listOf("tramadol", "ultram"),
            keywords2 = listOf("sertraline", "fluoxetine", "lexapro", "escitalopram", "duloxetine", "cymbalta"),
            severity = InteractionSeverity.HIGH,
            description = "Concomitant use of Tramadol with SSRIs/SNRIs lowers the seizure threshold and creates a high risk of Serotonin Syndrome.",
            recommendation = "Seek immediate medical guidance if you experience tremor, confusion, agitation, or rapid heartbeat."
        ),
        Rule(
            keywords1 = listOf("magnesium"),
            keywords2 = listOf("ciprofloxacin", "cipro", "levofloxacin", "doxycycline"),
            severity = InteractionSeverity.MINOR,
            description = "Magnesium chelates quinolone and tetracycline antibiotics, decreasing antibiotic efficacy.",
            recommendation = "Take antibiotics 2 hours before or 4-6 hours after magnesium supplements."
        ),
        Rule(
            keywords1 = listOf("ginkgo", "ginkgo biloba", "garlic supplement", "vitamin e"),
            keywords2 = listOf("aspirin", "warfarin", "ibuprofen"),
            severity = InteractionSeverity.MODERATE,
            description = "High-dose herbal supplements like Ginkgo Biloba have mild antiplatelet effects that can compound bleeding risks when taken with NSAIDs or blood thinners.",
            recommendation = "Inform your physician before starting herbal supplements alongside antiplatelet medications."
        ),
        Rule(
            keywords1 = listOf("grapefruit", "grapefruit juice"),
            keywords2 = listOf("atorvastatin", "simvastatin", "lipitor", "zocor", "amlodipine"),
            severity = InteractionSeverity.MODERATE,
            description = "Grapefruit inhibits CYP3A4 enzymes in the intestine, leading to elevated statin or blood pressure medication concentrations and increasing risk of muscle toxicity (rhabdomyolysis).",
            recommendation = "Avoid consuming large quantities of grapefruit or grapefruit juice while taking statins."
        )
    )

    suspend fun analyzeStack(medications: List<MedicationItem>): List<InteractionAlert> {
        val alerts = mutableListOf<InteractionAlert>()

        if (medications.size < 2) return emptyList()

        // 1. First, check RxNav NIH API if network is available
        try {
            val rxcuis = medications.mapNotNull { it.rxcui }.filter { it.isNotBlank() }
            if (rxcuis.size >= 2) {
                val rxcuisParam = rxcuis.joinToString("+")
                val response = rxNavService.getInteractionsForList(rxcuisParam)
                val typeGroups = response.fullInteractionTypeGroup
                if (!typeGroups.isNullOrEmpty()) {
                    for (group in typeGroups) {
                        group.fullInteractionType?.forEach { interactionType ->
                            interactionType.interactionPair?.forEach { pair ->
                                val concepts = pair.interactionConcept
                                if (concepts != null && concepts.size >= 2) {
                                    val name1 = concepts[0].minConceptItem?.name ?: "Drug 1"
                                    val name2 = concepts[1].minConceptItem?.name ?: "Drug 2"
                                    val severityStr = pair.severity?.lowercase() ?: ""
                                    val severity = when {
                                        severityStr.contains("high") || severityStr.contains("severe") -> InteractionSeverity.HIGH
                                        severityStr.contains("moderate") -> InteractionSeverity.MODERATE
                                        else -> InteractionSeverity.MINOR
                                    }
                                    val desc = pair.description ?: "Potential interaction identified by NIH RxNav."
                                    alerts.add(
                                        InteractionAlert(
                                            id = "rxnav_${name1}_$name2",
                                            med1Name = name1,
                                            med2Name = name2,
                                            severity = severity,
                                            description = desc,
                                            recommendation = "Review this potential drug-drug interaction with your doctor or pharmacist.",
                                            source = "NIH RxNav API"
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            // Fallback gracefully to rule database if network call fails or RxCUI missing
        }

        // 2. Check local rule database (matches by brand/generic/supplement names and handles non-RxCUI supplements)
        for (i in medications.indices) {
            for (j in i + 1 until medications.size) {
                val med1 = medications[i]
                val med2 = medications[j]

                for (rule in ruleDatabase) {
                    if (rule.matches(med1.name, med2.name)) {
                        val alertId = "rule_${med1.id}_${med2.id}_${rule.severity}"
                        // Only add if not already captured by RxNav API
                        if (alerts.none { it.med1Name.equals(med1.name, ignoreCase = true) && it.med2Name.equals(med2.name, ignoreCase = true) }) {
                            alerts.add(
                                InteractionAlert(
                                    id = alertId,
                                    med1Name = med1.name,
                                    med2Name = med2.name,
                                    severity = rule.severity,
                                    description = rule.description,
                                    recommendation = rule.recommendation,
                                    source = "Clinical Rule Engine"
                                )
                            )
                        }
                    }
                }
            }
        }

        return alerts
    }

    private data class Rule(
        val keywords1: List<String>,
        val keywords2: List<String>,
        val severity: InteractionSeverity,
        val description: String,
        val recommendation: String
    ) {
        fun matches(name1: String, name2: String): Boolean {
            val n1 = name1.lowercase()
            val n2 = name2.lowercase()

            val m1 = keywords1.any { n1.contains(it) } && keywords2.any { n2.contains(it) }
            val m2 = keywords2.any { n1.contains(it) } && keywords1.any { n2.contains(it) }
            return m1 || m2
        }
    }
}
