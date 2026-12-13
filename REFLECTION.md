I believe that the messiest entry is probably the very last one, which had to do with implementing a special ability that required the player to defeat a certain amount of enemies to use, and would completely freeze all enemies for short time.  

Prompt: "The player will have an "timestop ultimate" that will completely stop the movement of everything other than the player character. The ability needs to be charged up, which is done by defeating an enemy. The ability required 15 enemies before it can be used by pressing C. After it is used, it lasts for 5 second, with a 10 second cooldown before it can start being charged again."  

The reason why I think this was the messiest was simply because it was the only one that had a problem not from something I forgot to include in the prompt, but something I did include in the prompt.  

I had the issue where, after the first use, I wouldn't see the ability be charged when an enemy was defeated.  

This is the excerpt of code that was causing this:  

    // How long (ms) the player must wait after a timestop ends before it can
    // begin charging again.
    private static final int TIMESTOP_COOLDOWN_MS = 10000;
    // Number of movement ticks before the timestop can start being charged again
    private static final int TIMESTOP_COOLDOWN_TICKS = TIMESTOP_COOLDOWN_MS / MOVE_INTERVAL;

These variables were used as a "cooldown," which I did specify in my prompt. The problem was that, not only did I forget I asked that in the prompt, but the agent didn't add any indicator in the UI to explicitely show that the ability was on cooldown like there is for the other two.  

I was looking through the code to try and figure the issue out, but I guess I glossed over this, since the agent caught it when I asked it to try and fix the issue. When it told me about the cooldown, I just asked for it to remove it entirely.  

I think the main thing I'm going to do differently next time is to simply put a lot more specification into my prompts, along with going over it multiple times to make sure it is exactly the way I want it. I do believe I got better at prompting the agent as I went along, as I don't particularly like using generative AI, so it isn't something I had any experience with.