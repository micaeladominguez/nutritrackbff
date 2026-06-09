package com.nutritrack.model

import jakarta.persistence.*
import java.time.LocalDateTime
import java.util.UUID

// This mirrors Supabase's auth.users table via a view or direct JDBC
// We manage our own users table for Spring Security
@Entity
@Table(name = "app_users")
data class AppUser(
    @Id @GeneratedValue val id: UUID = UUID.randomUUID(),
    @Column(unique = true, nullable = false) val email: String,
    @Column(nullable = false) var password: String,  // bcrypt hashed
    @Column(nullable = false) var name: String,
    @Column(name = "created_at") val createdAt: LocalDateTime = LocalDateTime.now()
)
