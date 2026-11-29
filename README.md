# Custom Paintings (Fabric, Minecraft Java 1.21.11)

Client-side mod: only you see your images. Needs Fabric Loader and Fabric API.

## Build the .jar
This source has not been compiled against Minecraft yet.

On your PC (Java 21 and Gradle 9.2+ installed): run `gradle build` in this folder.
The mod is `build/libs/custompaintings-1.0.0.jar` (not the "-sources" one).

Without installing Gradle: upload the contents of this folder (including `.github`)
to a new GitHub repository, open the Actions tab, run "Build mod", and download
the `custompaintings-jar` file from the finished run. If `.github` does not upload
(it can be hidden on your PC), use Add file > Create new file, name it
`.github/workflows/build.yml`, and paste in that file's contents.

## Use
1. Put the jar and Fabric API in your `mods` folder.
2. Press End, then "Open images folder". Add .jpg or .png files.
3. Right-click a painting and click an image. "Size" picks Fill, Fit or Stretch.
4. End > Settings lists changed paintings with picture, coordinates and Delete.

Sneak + right-click does the normal vanilla action.
A change is saved by world/server, dimension, position and wall side, so a new
painting hung in the same spot shows the image until you delete the entry.
Renaming a world folder or using a different server address counts as a new place.
Transparent areas of a PNG show as black.
