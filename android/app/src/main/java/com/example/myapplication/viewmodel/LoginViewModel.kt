package com.example.myapplication.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

class LoginViewModel : ViewModel() {

    // Legacy UI-state holder only. Authentication belongs exclusively to AuthRepository.
    // ESTADOS DE PANTALLA
    var mail by mutableStateOf("")
        private set

    var pass by mutableStateOf("")
        private set

    fun cambiarMail(nuevoMail: String) {
        mail = nuevoMail
    }

    fun cambiarPass(nuevaPass: String) {
        pass = nuevaPass
    }

    fun validarLogin(): Boolean {
        return false
    }
}