package com.cs407.fridgelens.ui.navigation

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.HasDefaultViewModelProviderFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * Gives every ViewModel created inside [content] a store that belongs to
 * [uid]. They survive rotation like normal, but are cleared when that account
 * signs out, so nothing one account loaded (its repositories, its database)
 * is still in memory when the next account signs in.
 */
@Composable
fun AccountScope(uid: String?, content: @Composable () -> Unit) {
    val stores: AccountViewModelStores = viewModel()
    LaunchedEffect(uid) { stores.keepOnly(uid) }

    if (uid == null) {
        content()
        return
    }
    val app = LocalContext.current.applicationContext as Application
    val owner = remember(uid) {
        object : ViewModelStoreOwner, HasDefaultViewModelProviderFactory {
            override val viewModelStore: ViewModelStore = stores.storeFor(uid)
            override val defaultViewModelProviderFactory: ViewModelProvider.Factory =
                ViewModelProvider.AndroidViewModelFactory.getInstance(app)
            // The screens' factories read the Application from here.
            override val defaultViewModelCreationExtras: CreationExtras =
                MutableCreationExtras().apply { set(APPLICATION_KEY, app) }
        }
    }
    CompositionLocalProvider(LocalViewModelStoreOwner provides owner) { content() }
}

/** Lives in the activity, so the per-account stores outlast rotation. */
class AccountViewModelStores : ViewModel() {
    private val stores = mutableMapOf<String, ViewModelStore>()

    fun storeFor(uid: String): ViewModelStore = stores.getOrPut(uid) { ViewModelStore() }

    /** Clears the stores of accounts that are no longer signed in. */
    fun keepOnly(uid: String?) {
        stores.keys.filter { it != uid }.forEach { stores.remove(it)?.clear() }
    }

    override fun onCleared() {
        stores.values.forEach { it.clear() }
        stores.clear()
    }
}
