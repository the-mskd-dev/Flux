# Keep the Watch record outside the Media row, and read a failed scan as an Unavailable source

Status and Progress used to live only on the Media row. The Light sync removes every Missing file right after the scan, and that deletion took the progress with it. It happened when a scan came back incomplete or empty (`MediaStoreFilesDataSource` returned an empty list on a `null` cursor and always reported itself available, and `SafFilesDataSource` swallowed traversal errors or `null` cursors), or when a file's `path` changed (a MediaStore `_ID` is part of the path and can change on reindexation). The recreated Media restarted at "to watch", at 0.

Flux now stores the **Watch record** (Status and Progress) in its own table, keyed on `(artworkId, mediaId)`, or on the file name for the Unknown Artwork. A recreated Media takes its Watch record back. A Missing file no longer purges it: only removing a Source with its Media, or deleting an Artwork, does. A failed or unauthorised scan makes its Source an Unavailable source for that Sync, instead of a Source with no files.

## Considered Options

- **Fallback by file name in `MediasDao.upsertFromSync`**: does not work, because `MissingFilesStep` deletes the old row before `CatalogStep` upserts the new one, so there is nothing left to match. It would also be ambiguous when two files share a name.
- **Run `MissingFilesStep` after `CatalogStep`** so the old row is still there: it would make the fallback above work, but it changes the Sync order, keeps the progress tied to a row that can still be deleted, and stays ambiguous on duplicate names.
- **Suspect-scan guard** (ratio of files seen, or two consecutive scans before deletion): needs an arbitrary threshold or persisted state, and is not needed once deletion no longer loses progress.
- **Only fix incomplete scans and accept the loss on a path change**: leaves the changed-path case losing progress.

## Consequences

- A Room migration adds the Watch record table. It is hard to undo once released.
- `Manual identification` and `Identification reset` must re-key the Watch record together with the Media.
- A Media that returns after being a Missing file gets its progress back, even months later. Orphaned records are small and stay until their Source or Artwork is deleted.
- The scan of a `FilesDataSource` must signal failure explicitly. It must never return an empty list to mean "could not read".
