// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer and Concat contributors
// SPDX-FileCopyrightText: 2026 CapCraft contributors

//! The Java VM and the app's context, for the parts of the engine that
//! reach Android's own services through them: the sound device (cpal opens
//! it through `ndk-context`).
//!
//! The Kotlin bindings load this library through JNA, which never calls
//! `JNI_OnLoad`; so the app also loads it once with `System.loadLibrary`
//! (which does) and then hands its context over through
//! `NativeContext.init`. The only unsafe code in the crate is here: two
//! pointers kept for the life of the process.
#![allow(unsafe_code)]

use std::ffi::c_void;
use std::sync::atomic::{AtomicPtr, Ordering};

use jni_sys::{JNI_VERSION_1_6, JNIEnv, JavaVM, jclass, jint, jobject};

static VM: AtomicPtr<JavaVM> = AtomicPtr::new(std::ptr::null_mut());

/// Called by the system when `System.loadLibrary` loads this library: the
/// Java VM, kept for [`Java_io_github_artcraftandroid_capcraft_NativeContext_init`].
///
/// # Safety
///
/// The system passes a valid JavaVM pointer that lives as long as the
/// process.
#[unsafe(no_mangle)]
pub unsafe extern "system" fn JNI_OnLoad(vm: *mut JavaVM, _reserved: *mut c_void) -> jint {
    VM.store(vm, Ordering::Release);
    JNI_VERSION_1_6
}

/// `NativeContext.init(context)`: keeps a global reference to the app's
/// context and gives it, with the VM, to `ndk-context` and FFmpeg. Later
/// calls do nothing once one has succeeded.
///
/// # Safety
///
/// Called by the Java VM with a valid environment and a live context object.
#[unsafe(no_mangle)]
pub unsafe extern "system" fn Java_io_github_artcraftandroid_capcraft_NativeContext_init(
    env: *mut JNIEnv,
    _class: jclass,
    context: jobject,
) {
    // Set only once the context is handed over, so a call that failed (no
    // VM yet, a failed global reference) leaves the next call free to try
    // again; a `Once` was spent by the failure too (audit A-33).
    static DONE: std::sync::Mutex<bool> = std::sync::Mutex::new(false);
    let mut vm = VM.load(Ordering::Acquire);
    if vm.is_null() && !env.is_null() {
        // SAFETY: `env` is the calling thread's valid JNI environment.
        unsafe {
            if let Some(get_java_vm) = (**env).GetJavaVM {
                let mut queried: *mut JavaVM = std::ptr::null_mut();
                if get_java_vm(env, &mut queried) == 0 && !queried.is_null() {
                    VM.store(queried, Ordering::Release);
                    vm = queried;
                }
            }
        }
    }
    if vm.is_null() || env.is_null() || context.is_null() {
        log::warn!("android: no Java VM or context to hand to the engine");
        return;
    }
    let mut done = DONE.lock().unwrap_or_else(|poisoned| poisoned.into_inner());
    if *done {
        return;
    }
    // SAFETY: `env` is the calling thread's environment, valid for this
    // call; the function table it points to is the VM's.
    let global = unsafe {
        match (**env).NewGlobalRef {
            Some(new_global_ref) => new_global_ref(env, context),
            None => std::ptr::null_mut(),
        }
    };
    if global.is_null() {
        // A failed NewGlobalRef can leave an exception pending, which would
        // abort the VM at the next JNI call from this thread.
        // SAFETY: as above, `env` is this thread's valid environment.
        unsafe {
            if let (Some(check), Some(clear)) = ((**env).ExceptionCheck, (**env).ExceptionClear)
                && check(env) != 0
            {
                clear(env);
            }
        }
        log::warn!("android: could not keep the app's context");
        return;
    }
    // SAFETY: both pointers stay valid for the life of the process: the VM
    // is the process's, and the global reference is never deleted.
    unsafe { ndk_context::initialize_android_context(vm.cast(), global.cast()) };
    // FFmpeg is built with --enable-jni --enable-mediacodec; without the VM
    // its MediaCodec wrappers cannot reach Android's codec list.
    // SAFETY: the VM outlives the process, as above.
    unsafe { concat_media::set_android_java_vm(vm.cast()) };
    *done = true;
    log::info!("android: context handed to the engine");
}
