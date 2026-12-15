package com.example.models

enum class FrameMaterial(val displayName: String) {
    METAL("Metal"),
    PASTA("Pasta"),
}

enum class FrameCategory(
    val displayName: String,
    val material: FrameMaterial,
) {
    HOMBRE_PASTA("Hombre - Pasta", FrameMaterial.PASTA),
    HOMBRE_METAL("Hombre - Metal", FrameMaterial.METAL),
    MUJER_PASTA("Mujer - Pasta", FrameMaterial.PASTA),
    MUJER_METAL("Mujer - Metal", FrameMaterial.METAL),
    NINO_PASTA("Niño - Pasta", FrameMaterial.PASTA),
    NINO_METAL("Niño - Metal", FrameMaterial.METAL),
}

enum class MovementType(val displayName: String) {
    ENTRADA("ENTRADA"),
    SALIDA("SALIDA"),
}

enum class LensIndication(val displayName: String) {
    LEJOS("Lejos"),
    CERCA("Cerca"),
    BIFOCAL("Bifocal"),
    PROGRESIVO("Progresivo"),
    PERMANENTE("Permanente"),
    OTROS("Otros"),
}

enum class JobStatus(val displayName: String) {
    PENDIENTE("PENDIENTE"),
    ENTREGADO("ENTREGADO"),
}
