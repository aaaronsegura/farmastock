package cl.inacap.farmastock.domain.model

/** Funcionalidades visibles de la app. Cada una corresponde a casos de uso de la Tabla 10 del informe. */
enum class Feature {
    PRODUCTS,       // CU-02
    ENTRY,          // CU-03 (+ CU-07 código interno)
    EXIT,           // CU-04
    STOCK_QUERY,    // CU-05
    LOT_TRACE,      // CU-06
    ALERTS,         // CU-08
    ALTERNATIVES,   // CU-09
    USERS,          // CU-10
    REPORTS         // CU-11
}

/** Matriz rol → funcionalidades, tomada de los actores de la Tabla 10. */
fun Role.features(): List<Feature> = when (this) {
    Role.BODEGUERO -> listOf(
        Feature.ENTRY, Feature.EXIT, Feature.STOCK_QUERY, Feature.LOT_TRACE, Feature.PRODUCTS
    )
    Role.QUIMICO_FARMACEUTICO -> listOf(
        Feature.STOCK_QUERY, Feature.LOT_TRACE, Feature.ALERTS, Feature.ALTERNATIVES, Feature.PRODUCTS
    )
    Role.ADMINISTRADOR -> listOf(
        Feature.ALERTS, Feature.REPORTS, Feature.USERS
    )
}
