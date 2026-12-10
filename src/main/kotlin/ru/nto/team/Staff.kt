package ru.nto.team

import jakarta.persistence.*

@Entity
@Table(name = "staff")
class Staff(
    @field:Id @field:GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long = 0,
    @field:Column(nullable = false, unique = true, length = 4)
    var code: String = "",
    @field:Column(name = "full_name", nullable = false, length = 150)
    var fullName: String = "",
)
