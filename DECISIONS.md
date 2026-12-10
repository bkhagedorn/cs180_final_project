### CS 180 Project 5 - Brayden Hagedorn


## Extra Feature 
The extra feature for this game is the player's ability to control time (slowing down enemies/speeding up player). This makes the game a bit more complicated for the player, while also giving them an ability to mess aroudn with. The test for this check on if it actually changes the state of the player/enemies properly.


## Decomposition
- Step 1: Player movement - test
- Step 2: Gravity - test
- Step 3: Stage geometry - eyes + test
- Step 4: Player shooting -eyes + test
- Step 5: Health - eyes + run
- Step 6: Enemies - eyes + test
- Step 7: Title, lose, victory screen - eyes + test
- Step 8: Twist, part 1: Speeding up player speed - test
- Step 9: Twist, part 2: Slowing enemies down - test
- Step 10: Twist, part 3: Timestop ultimate - test

## Tour
todo

## Entries

# Entry 1 - Player movement
Prompt(s): 
- "In Main.java, write a KeyListener that will allow the user to use the arrow keys to move the player sprite"  
- "There is a delay whenever I hold down one of the movement keys."

Result:
- ACCEPTED diff; it added methods to Sprite.java and PixelSprite.java to allow for changing the X and Y values of sprites, then added the listener to main. 
- ACCEPTED diff; it replaced the previous movement code, as KeyListener only continously moved when the OS keyboard auto-repeated, which has a ~500 ms initial delay.

Verified by: ran Main.java, player sprite moved when arrow keys were pressed  

Went wrong: The agent used the wrong imports for KeyAdapter and KeyEvent at first. Also, there is a delay between the first time the sprite moves and when it recognizes that that button is being held down and keeps moving the sprite

# Entry 2 - Gravity
Prompt(s):
- "Add gravity to the player character."
- "Make it so the bottom of the screen is a boundary, meaning the player can't fall past it."

Result:
- ACCEPTED diff; it added variable for gravity and a limit for terminal velocity and whatnot.
- ACCEPTED diff; added code to PixelSprite to get the height of an image, which it uses to detect the bottom of the screen and stop the player character from falling past it

Verified by: ran Main.java, player fell. Pressing the up arrow makes the player jump.

Went wrong: I assumed this would happened when I gave the prompt, but the player immediately falls past the boundary of the screen.