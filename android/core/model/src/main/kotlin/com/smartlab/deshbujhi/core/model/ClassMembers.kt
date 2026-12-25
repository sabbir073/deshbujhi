package com.smartlab.deshbujhi.core.model

/** A person of a class as everybody in it sees them. */
data class ClassMember(
    val userId: String,
    val username: String,
    val displayName: String,
    val avatar: String?,
    val frame: String?,
    val level: Int,
    val relation: Relation,
)

/** The teacher and the students of a class, the students by name. */
data class ClassMembers(val teacher: ClassMember, val students: List<ClassMember>)
