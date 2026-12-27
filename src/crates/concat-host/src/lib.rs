// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah and Concat contributors

//! What the editor window needs that is not the edit itself.
//!
//! The edit lives in `concat-project`, pixels in `concat-render` and
//! `concat-export`, files in `concat-media`. This crate is the layer the
//! window talks to: it opens a project folder as a [`session::Session`],
//! keeps the recents list, caches waveforms and filmstrips beside the
//! project, composites the paused monitor's true frame, plays the audible
//! clips, finds the masks behind cutouts, measures the camera shake stabilized
//! clips take out, packs templates, and holds the
//! one-at-a-time slots for long jobs.
//!
//! The window calls these functions in-process, and the doctrine is that
//! no editing decision is made here. If a function starts deciding what an
//! edit means, it belongs in `concat-project`.
//!
//! Nothing here knows about a window. Long work reports through callbacks
//! and cancels through flags, and the caller decides which thread it runs on.

pub mod brush;
pub mod cards;
pub mod consolidate;
pub mod crash;
pub mod cutout;
pub mod dirs;
pub mod enhance;
pub mod export;
pub mod jobs;
pub mod lock;
pub mod logs;
pub mod machine;
pub mod media;
pub mod memory;
pub mod models;
pub mod net;
pub mod playback;
pub mod preview;
pub mod projects;
pub mod proxy;
pub mod record;
pub mod reverse;
mod route;
pub mod scrub;
pub mod session;
pub mod sounds;
pub mod stabilize;
pub mod templates;
pub mod titles;
pub mod updates;
pub mod voices;

pub use brush::{Brushes, RegionRequest};
pub use cutout::{AnalyseRequest, Cutouts};
pub use dirs::AppDirs;
pub use enhance::{EnhanceRequest, Enhancers};
pub use jobs::{Job, SingleFlight};
pub use projects::ProjectInfo;
pub use reverse::{ReverseRequest, Reversers};
pub use session::{EditorView, Session, SettingsView};
pub use stabilize::{StabilizeRequest, Stabilizers};
pub use titles::{TitleClip, Titles};

/// Gives playback room while a background copy (a proxy, a scrub copy) is
/// being written: when the playhead is moving, the writer sleeps briefly
/// each frame, so writing the copy slows by roughly half instead of
/// competing with the picture for the phone's cores - the first seconds
/// of a clip used to stutter until its proxy landed. Paused, the writer
/// runs at full speed, so the copy is ready before it is needed.
pub(crate) fn yield_to_playback() {
    if scheduler()
        .cursor()
        .is_some_and(|cursor| cursor.rate != 0.0)
    {
        std::thread::sleep(std::time::Duration::from_millis(12));
    }
}

/// The one scheduler every decode for the screen goes through: the
/// monitor's frames and the frames ahead of the playhead first, then
/// filmstrips, the bin's artwork and proxies in turn, on a few threads
/// with one always kept clear of the background work. Owns the reader
/// pool the monitors read; see `concat_media::Prefetcher`.
pub fn scheduler() -> &'static std::sync::Arc<concat_media::Prefetcher> {
    static SCHEDULER: std::sync::OnceLock<std::sync::Arc<concat_media::Prefetcher>> =
        std::sync::OnceLock::new();
    SCHEDULER.get_or_init(|| {
        std::sync::Arc::new(concat_media::Prefetcher::with_defaults(
            // The frame cache is a share of the machine's memory, not one
            // size for a small laptop and a workstation alike.
            std::sync::Arc::new(concat_media::ReaderPool::sized_for(memory::total())),
        ))
    })
}
