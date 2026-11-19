package cl.duoc.aquacheck.model

fun PreChequeo.visiblePara(rol: Rol): Boolean = rol != Rol.BUZO || rolResponsable == Rol.BUZO
