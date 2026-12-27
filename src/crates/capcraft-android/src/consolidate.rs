// SPDX-License-Identifier: AGPL-3.0-or-later
//! Merge selected main-track clips into one rendered clip (baked compound).
//! The engine freezes the selection, renders it alone, then replaces it in
//! one undo step; stale selections are refused by `Consolidation`.

use concat_project::Command;
use concat_project::model::MediaOrigin;
use serde_json::Value;

use crate::session::{MobileSession, TimelineView};
use crate::{MobileError, context};

/// Per-clip notes that must not survive onto the merged clip (it keeps the
/// first clip's id, so old toggles could resurrect an old file).
const NOTES: [&str; 8] = [
    "capcraftAnimations",
    "capcraftQuality",
    "capcraftBackgrounds",
    "capcraftDeflickered",
    "capcraftBlurred",
    "capcraftSmoothed",
    "capcraftStabilized",
    "capcraftIsolated",
];

#[uniffi::export]
impl MobileSession {
    /// Renders the chosen clips into one file and replaces them with it.
    /// One undo brings the originals back.
    pub fn consolidate(&self, clip_ids: Vec<String>) -> Result<TimelineView, MobileError> {
        let context = context()?;
        let job = context
            .exporter
            .begin()
            .map_err(|_| MobileError::Busy("An export is already running.".to_owned()))?;
        let (plan, request, output) = {
            let state = self.lock();
            let project = state.session.project();
            // Backgrounds and body effects are Android-side notes the render
            // does not bake; merging those clips would lose or orphan them.
            let extra = &project.active().extra;
            let has_note = |key: &str| {
                extra
                    .get(key)
                    .and_then(Value::as_object)
                    .is_some_and(|notes| clip_ids.iter().any(|id| notes.contains_key(id)))
            };
            if extra.contains_key(crate::background::KEY) || has_note(crate::background::CLIPS_KEY)
            {
                return Err("Remove the background before merging these clips."
                    .to_owned()
                    .into());
            }
            if has_note(crate::body::BODY) {
                return Err("Remove the body effect before merging these clips."
                    .to_owned()
                    .into());
            }
            let plan = concat_host::consolidate::Consolidation::new(project, &clip_ids)?;
            let folder = std::path::PathBuf::from(state.session.path()).join("media");
            std::fs::create_dir_all(&folder)
                .map_err(|e| format!("could not create {}: {e}", folder.display()))?;
            let stamp = std::time::SystemTime::now()
                .duration_since(std::time::UNIX_EPOCH)
                .map(|d| d.as_millis())
                .unwrap_or(0);
            let output = folder.join(format!("merged-{stamp}.mp4"));
            let request = plan.request(project, &folder, &output);
            (plan, request, output)
        };
        let cancel = job.cancel_handle();
        let rendered = concat_host::export::run(&request, &cancel, |_| {});
        drop(job);
        if let Err(message) = rendered {
            let _ = std::fs::remove_file(&output);
            return Err(message.into());
        }
        let mut item = concat_host::media::probe(&output.to_string_lossy())?.to_new_media();
        item.origin = Some(MediaOrigin::Processed);
        // Replacement and note clearing in one locked, atomic batch.
        let mut state = self.lock();
        let command = plan.replacement(state.session.project(), item)?;
        let mut commands = vec![command];
        for key in NOTES {
            if let Some(Value::Object(notes)) = state.session.project().active().extra.get(key) {
                if clip_ids.iter().any(|id| notes.contains_key(id)) {
                    let mut notes = notes.clone();
                    for id in &clip_ids {
                        notes.remove(id);
                    }
                    commands.push(Command::SetTimelineExtra {
                        key: key.to_owned(),
                        value: Some(Value::Object(notes)),
                    });
                }
            }
        }
        let created = Self::apply_all(&mut state, commands, None)?;
        Ok(Self::changed(&mut state, created))
    }
}
