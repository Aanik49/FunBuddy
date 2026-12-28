package com.funbuddy.app.ui

import android.Manifest.permission.WRITE_EXTERNAL_STORAGE
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.funbuddy.app.R
import com.funbuddy.app.data.Creation
import com.funbuddy.app.data.fileUri
import com.funbuddy.app.data.galleryNeedsPermission
import com.funbuddy.app.data.saveToGallery
import com.funbuddy.app.data.sharePicture
import com.funbuddy.app.data.Store
import com.funbuddy.app.maker.MakerBase
import com.funbuddy.app.maker.ProjectModel

/** Puts a meme or GIF in the phone's gallery. Asks for the storage permission first where Android still needs it. */
@Composable
fun rememberSaver(model: MakerBase, onSaved: () -> Unit = {}): (suspend () -> Creation) -> Unit {
    val context = LocalContext.current
    var waiting by remember { mutableStateOf<(suspend () -> Creation)?>(null) }
    fun save(work: suspend () -> Creation) = model.work(R.string.save_failed) {
        val made = work()
        context.saveToGallery(made.file, made.type)
        Toast.makeText(context, R.string.saved_to_gallery, Toast.LENGTH_SHORT).show()
        onSaved()
    }
    val ask = rememberLauncherForActivityResult(RequestPermission()) { allowed ->
        if (allowed) waiting?.let(::save) else model.problem = R.string.gallery_denied
        waiting = null
    }
    return { work ->
        if (galleryNeedsPermission && context.checkSelfPermission(WRITE_EXTERNAL_STORAGE) != PERMISSION_GRANTED) {
            waiting = work
            ask.launch(WRITE_EXTERNAL_STORAGE)
        } else save(work)
    }
}

/** Opens Android's share menu. Starter GIFs become a file only now, so the work may take a moment. */
@Composable
fun rememberSharer(model: MakerBase): (suspend () -> Creation) -> Unit {
    val context = LocalContext.current
    return { work ->
        model.work(R.string.save_failed) {
            val made = work()
            context.startActivity(sharePicture(context.fileUri(made.file), made.type))
        }
    }
}

/** Shows one of the user's own memes or GIFs big, to share, save or delete it. */
@Composable
fun CreationViewer(
    made: Creation, model: ProjectModel<*, *>, store: Store, @StringRes delete: Int, @StringRes deleteAsk: Int, onClose: () -> Unit,
    picture: @Composable () -> Unit,
) {
    var deleting by rememberSaveable { mutableStateOf(false) }
    val save = rememberSaver(model)
    val share = rememberSharer(model)
    Viewer(
        made.id in store.favorites, { store.toggleFavorite(made.id) }, onClose,
        actions = {
            IconTap(R.drawable.ic_share, R.string.share) { share { made } }
            IconTap(R.drawable.ic_download, R.string.save_to_phone) { save { made } }
            IconTap(R.drawable.ic_delete, delete) { deleting = true }
        },
        content = picture,
    )
    if (deleting) DeleteDialog(delete, stringResource(deleteAsk), { deleting = false }) {
        onClose()
        model.work(R.string.save_failed) {
            model.shelf.delete(made)
            store.forget(listOf(made.id))
        }
    }
}
