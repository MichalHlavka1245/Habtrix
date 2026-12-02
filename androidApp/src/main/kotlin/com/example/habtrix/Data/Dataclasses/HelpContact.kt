package com.example.habtrix.Data.Dataclasses

data class Telephones(
    val title: String,
    val time: String,
    val phoneNumber: String
)

data class KackoContact(
    val email: String,
    val region: String
)

data class Chat(
    val name : String,
    val time : String? = null,
    val link : String
)
