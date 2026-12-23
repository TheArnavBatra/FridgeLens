package com.cs407.fridgelens.ui.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cs407.fridgelens.data.auth.AuthRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Who is signed in, for the app root to choose between the signed-out flow and
 * the tabbed app. Lives in the activity, so it outlasts rotation and sign-out.
 */
class SessionViewModel(auth: AuthRepository = AuthRepository()) : ViewModel() {

    /** The signed-in user's uid, or null when signed out. */
    val uid: StateFlow<String?> = auth.authState
        .map { user -> user?.uid }
        // Starts from the current user, so someone already signed in never sees a flash of Welcome.
        .stateIn(viewModelScope, SharingStarted.Eagerly, auth.currentUser?.uid)
}
