# Android Exercise

## Github Explorer

#### Your mission: Build a small Android app that lets people browse public Github repos and dive into the details of any repo that catches their eye.

### Must-have features
1. Repositories screen
	- Two-column grid of public repositories. Each column element (repository) should display name, owner avatar and short description.
	- Top app-bar title: “Github Repositories”.
	- Tapping an element navigates to the corresponding details screen.

2. Repository details screen
	- Shows the selected repo’s info: name, description, statistics like stars and forks, last update, and anything else you find relevant.
	- App-bar title = repo name (ellipsised if too long).

3. Search by language **OR** sort options (pick one)
	<ol type="a">
	<li>A search box at the top of the Repositories screen lets the user filter repos by programming language (e.g. “kotlin”, “Rust”).</li>
	<li>Toolbar button opens a menu/dialog letting users order the list by stars, last updated, forks—or combine them if you’d like.</li>
	</ol>

### Nice-to-have extras (pick any, all, or none)
1. Pull-to-refresh on the list.
2. Offline mode so the list still appears without network.
3. Shared element transition from list to details screen.

### Ground rules and recommendations
1. You can use the public Github API (either [REST](https://docs.github.com/en/rest?apiVersion=2022-11-28) or [GraphQL](https://docs.github.com/en/graphql)) with no authentication. Just be mindful that unauthenticated requests have rate limits ([REST](https://docs.github.com/en/rest/using-the-rest-api/rate-limits-for-the-rest-api?apiVersion=2022-11-28&versionId=free-pro-team%40latest&category=repos&subcategory=repos) and [GraphQL](https://docs.github.com/en/graphql/overview/rate-limits-and-node-limits-for-the-graphql-api?versionId=free-pro-team%40latest&productId=graphql)).
2. Use whatever libraries, patterns, and data-storage solutions you’re comfortable with (Keep external dependencies reasonable). 
3. Kotlin + Jetpack Compose are encouraged but not mandatory. KMP and CMP are also accepted.
4. It's OK (actually good) to use AI tools – just be ready to walk us through any generated code or decisions. We expect clean, well-structured code that you understand thoroughly. 
5. Time box yourself. Ship what you can; We recommend spending 3-4 hours on this exercise (with AI). Ship what you can—polish over breadth is preferred.
6. Commit your work regularly with clear, descriptive commit messages. 

### What we're looking for
We want to understand your development and architecture skills. Focus on demonstrating how you structure code, make technical decisions, and solve problems. We'd rather see a well-architected solution with fewer features than a rushed implementation of everything.

Specifically, we'll be evaluating:

- Android Fundamentals: Proficient use of Jetpack Compose and modern Kotlin features.
- User Experience: Proper loading states, error handling (network failures, empty results), and intuitive interactions.
- Code Quality: Clean, readable, well-structured code with appropriate comments where needed.
- Professional Practices: Clear git history and project documentation.

### Your Submission

Please include a brief **README.md** in your project explaining:
- How to build and run the app
- Key architectural decisions you made
- Any trade-offs or areas you'd improve with more time
- Ensure the code is on main branch

We are assuming you'll use AI, please ensure:
- You share an AI.md file with all the prompts used for the exercise - **This is not optional** and will allows us to understand better if you know what you're doing or not.
- Also share any configuration files: AGENTS.md, CLAUDE.md, SKILL.md, relevant MCPs or any Al configuration file that was used

**Checklist:**

Have you implemented all the must-have features?
- [ ] Yes
- [ ] No


Questions or need clarification? Feel free to reach out. Good luck, and we look forward to discussing your solution!
