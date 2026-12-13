### CS 180 Project 5 - Brayden Hagedorn


## Extra Feature 
The extra feature for this game is the player's ability to control time (slowing down enemies/speeding up player). This makes the game a bit more complicated for the player, while also giving them an ability to mess aroudn with. The test for this check on if it actually changes the state of the player/enemies properly.


## Decomposition
- Step 1: Player movement - test
- Step 2: Gravity - test
- Step 3: Stage geometry - eyes + test
- Step 4: Player shooting - eyes + tes 
- Step 5: Health - eyes + run
- Step 6: Enemies - eyes + test
- Step 7: Title, lose, victory screen - eyes + test
- Step 8: Twist, part 1: Speeding up player speed - test
- Step 9: Twist, part 2: Slowing enemies down - test
- Step 10: Twist, part 3: Timestop ultimate - test


## Tour

# Screens and flow
- Title screen: First thing you see after running Main.java
- A way to win/lose: You win by reaching the final doorway in stage 3, and lose by having your health reduced to 0
- Restarting: Pressing R on the victory or game over screen restarts the game
- Status: Cooldowns on special abilities in top left corner, timer in top middle, and health in top right corner


# The world
- Player character: Player controls a character that can move left and right, jump, and shoot their gun.
- Two different hazards: There are two different enemies; Grunts spawn starting from stage 1, while Mags spawn starting from stage 2
- Three different kinds of things that affect play: There are platforms that the player can stand on (that can occasionally contain Mags on stages 2 and 3), spikes that hurt the player on stage 3, and an exit door which the player is trying to get to
- At least three stages: There are 3 stages in the game, each containing more hazards than the last. Press Q to skip stages


# Art and animation
- Everything has its own picture: The player character and the enemies are png spritesheets, while everything else is drawn using Graphics2D
- Animations: The player character and the enemies all are animated with two-frame walk cycles


## Entries

# Entry 1 - Player movement
Prompt(s): 
- "In Main.java, write a KeyListener that will allow the user to use the arrow keys to move the player sprite"  
- "There is a delay whenever I hold down one of the movement keys."


Result:
- ACCEPTED all diffs; it added methods to Sprite.java and PixelSprite.java to allow for changing the X and Y values of sprites, then added the listener to main. 
- ACCEPTED all diffs; it replaced the previous movement code, as KeyListener only continously moved when the OS keyboard auto-repeated, which has a ~500 ms initial delay.

Verified by: ran Main.java, player sprite moved when arrow keys were pressed  

Went wrong: The agent used the wrong imports for KeyAdapter and KeyEvent at first. Also, there is a delay between the first time the sprite moves and when it recognizes that that button is being held down and keeps moving the sprite


# Entry 2 - Gravity
Prompt(s):
- "Add gravity to the player character."
- "Make it so the bottom of the screen is a boundary, meaning the player can't fall past it."

Result:
- ACCEPTED all diffs; it added variable for gravity and a limit for terminal velocity and whatnot.
- ACCEPTED all diffs; added code to PixelSprite to get the height of an image, which it uses to detect the bottom of the screen and stop the player character from falling past it

Verified by: ran Main.java, player fell. Pressing the up arrow makes the player jump.

Went wrong: I assumed this would happened when I gave the prompt, but the player immediately falls past the boundary of the screen.


# Entry 3 - Stage geometry
Prompt(s):
- "This game is meant to be a side-scrolling shooter. Create a default stage to use for testing, which should include occasional platforms for the player to jump on."
- "It seems like the player sprite is standing slightly above the ground and platforms."

Result:
- REJECTED first diff; while everything did seem mostly fine, I noticed it tried to add the frame to the panel, which would've broken the code. ACCEPTED the rest of the diffs; it added a function to the Sprite interface for horizontal collision, created new classes for platform and stages, and made it so the camera moved alongside the player (I was playing on making this a seperate task, so I'm glad it decided to go ahead and do that).
- ACCEPTED all diffs; it created a class to find out how many pixel of dead space there were in the player images, then made some adjustments so that the player wasn't floating a little above the ground and platforms. In retrospect, I could've just manually gone in and edited out the whitespace, but whatever.

Verified by: Ran and tested Main.java, the camera would follow along the player and there were platforms for the player to jump on.

Went wrong: The player sprite is floating a little bit above the ground.


# Entry 4 - Player shooting
Prompt(s): 
- "Since this game is meant to be a side-scrolling shooter, make it so the player shoots bullets whenever they press the space key. This should only be something that happens when the player presses the key, not when they hold down the button."

Result:
- ACCEPTED all diffs; agent added a new class for the bullets and wired it to the GUI in Main.java.

Verified by: Ran and tested Main.java, the player would shoot a single bullet when the space key is pressed, with no more being shot if the key was held down. The bullet correctly shot the direction the player was facing.

Went wrong: The bullet fired slightly away and upwards from the gun on the player sprite, which is fair since I'm not sure the agent can analyze images (?). I manually edited the code to make it seem more like the bullets were coming out of the barrel of the gun on the player sprite.


# Entry 5 - Health
Prompt(s):
- "While there are no enemies as of this moment, the player will be able to get hit three times before the lose the game. Add an indicator in the top right corner to show the players health."

Result:
- REJECT first diff; it tried to add health to PixelSprite.java, but I felt it would be more appropriate in Main.java. ACCEPTED the rest of the diffs; added an indicator for health

Verified by: Ran Main.java

Went wrong: Other than the first diff, nothing


# Entry 6 - Enemies
Prompt(s):
- "The first enemy I want to add to my game is a enemy that simply spawns from the right side of the screen and moves towards the left. The enemy reduces the player's health by one when the two touch. Its sprite is "grunt.png," which is a two frame spritesheet of its walk cycle."
- "There will also be a second enemy. This enemy occasionally spawns off screen, only on platforms. It walks to the edge of the platform before flipping around and going back the other direction. It also takes three shots to defeat, unlike the grunts. Its sprite is "mag.png," which is a two frame spritesheet of its walkcycle."

Result:
- ACCEPTED all diffs; created a new class to use for the enemy, then wired all the logic to do with spawning and collision into Main.java
- ACCEPTED all diffs; created a new class for the second enemy as well, practically the same logic as before.

Verified by: Ran and tested Main.java, grunts would occasionally spawn from the right side of the screen and were defeated with a single bullet, and also hurt the player when they touched. Same with the mag enemies that only spawn on platforms.

Went wrong: I forgot to specify that the enemies would be defeated with bullets, so there was no way to defeat them at first.


# Entry 7 - Title screen
Prompt(s):
- "Add a title screen with the game's name in the middle, "Spooter." Include a prompt saying to press enter to start the game."

Result: 
- ACCEPTED all diffs; add code to Main.java to not start the game until after enter has been pressed on the title screen.

Verified by: Ran Main.java and pressed enter.

Went wrong: The agent made it so the "press enter to start" prompt flashed really fast, which kinda hurt to look at.


# Entry 8 - Twist, part 1
Prompt(s):
- "The player is going to have a special ability to speed up their character's speed by 1.5x. This activates when the player presses Z, lasts for 5 seconds, and has a 10 second cooldown."

Result:
- Accepted all diffs; added code to Main.java to make the player speed up when Z is pressed. Also went out of its way to add UI for it, which is nice.

Verified by: Ran and tested Main.java, player sped up for 5 seconds when Z was pressed, and there was a 10 second cooldown before it could be activated again.

Went wrong: Nothing


# Entry 9 - Twist, part 2
Prompt(s):
- "The player is going to have an ability to slow all enemies in a bubble around their character down 0.5x speed. This is activated by pressing X, with a 5 second duration and a 10 second cooldown. There should be a visual indicator in the form of a light blue bubble around the player character, showing the radius of the ability."

Result:
- Accepted all diffs; add code to Main.java to have a bubble be created around the player that would slow down enemies when they are inside of it.

Verified by: Ran and tested Main.java, same with last entry

Went wrong: Bubble radius was quite small at first, so I manually edited the value to be bigger


# Entry 10 - Twist, part 3
Prompt(s):
- "The player will have an "timestop ultimate" that will completely stop the movement of everything other than the player character. The ability needs to be charged up, which is done by defeating an enemy. The ability required 15 enemies before it can be used by pressing C. After it is used, it lasts for 5 second, with a 10 second cooldown before it can start being charged again."

Result:
- Accepted all diffs; as with the previous twists, it added the code so that the player can stop the movement of all enemies whenever the C key is pressed and 15 enemies have been defeated, alongside adding it next to the other abilities in the UI.

Verified by: Rand and tested Main.java, defeated 15 enemies and pressed C, all enemies couldn't move

Went wrong: The bullets also stopped at first, which isn't something I originally intended.