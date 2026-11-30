# ODE Simulator

Desmos for differential equations: type an equation in LaTeX, see it move.

You write one item per line, the way you would on paper:
```
\ddot{\theta} = -\frac{g}{L}\sin\theta - \gamma\dot{\theta}
g = 9.81
L = 1
\gamma = 0.2
\theta(0) = 1
\dot{\theta}(0) = 0
```
and a web page shows the solution: θ against time and the phase portrait, with a slider for every constant and a play bar to watch it unfold. All the maths (parsing and solving) runs in Java; the browser only shows the results.

The project is built in independent parts. Each part takes one thing in and hands one thing out, so it can be built and tested on its own:

| Part | Takes in | Hands out | Status |
|---|---|---|---|
| 1. Solver | an `ODESystem` | a `Trajectory` (every variable at every time step) | ✅ done |
| 2. Parser | one line of LaTeX | an equation, a constant or a starting value | 🔨 tokenizer and trees done, expression parser in progress |
| 3. Glue | all the parsed lines | an `ODESystem` (second-order equations turned into first-order ones automatically) | planned |
| 4. API server | an HTTP request | the trajectory as JSON | planned |
| 5. Frontend | JSON | the Desmos-style page: editor, sliders, plots, playback | planned |

## Part 1: the solver

### The idea
Every system of ordinary differential equations can be written in one form:

$$\frac{d\mathbf{y}}{dt} = F(t, \mathbf{y})$$

where $\mathbf{y}$ holds every variable at once. Higher derivatives become extra variables. For example, a spring $\ddot x = -x$ becomes $\mathbf y = (x, v)$ with $F = (v,\ -x)$. This is the same design `scipy.integrate` uses.

### The two contracts (`core/`)
- **`ODESystem`**: what the solver receives. The starting value of each variable (kept in insertion order, so variable names and array positions always match) and the function $F$.
- **`Trajectory`**: what the solver returns. The variable names, the time of every step `t[k]`, and the state `y[k][i]` (variable `i` at step `k`; row 0 is the starting state).

### Integrators (`solver/`)
All of them implement one interface, so swapping methods is a one-word change:
```java
Integrator rk4 = new RK4Integrator();
Trajectory tr = rk4.solve(system, tEnd, steps);
```

| Integrator | Idea | Order |
|---|---|---|
| `EulerIntegrator` | Step along the slope at the start of the step | 1 |
| `RK2Integrator` (midpoint) | Peek halfway, use the slope there | 2 |
| `RK4Integrator` | Average four slope samples across the step (weights 1, 2, 2, 1) | 4 |

### Proof that they're correct
Each method is checked against equations with exact answers.

**Decay**, $\dot x = -x$, $x(0) = 1$, exact $x(1) = e^{-1}$. Error at $t = 1$:

| step size h | Euler | RK2 | RK4 |
|---|---|---|---|
| 0.1 | 1.920e-02 | 6.615e-04 | 3.332e-07 |
| 0.05 | 9.394e-03 | 1.592e-04 | 1.998e-08 |
| 0.025 | 4.647e-03 | 3.905e-05 | 1.223e-09 |
| **error ÷ when h halves** | **≈ 2** | **≈ 4** | **≈ 16** |

Halving the step divides the error by $2^{\text{order}}$, exactly as theory predicts.

**Spring**, $\ddot x = -x$, $x(0) = 1$, $\dot x(0) = 0$, after one full swing ($t = 2\pi$). The exact answer is $x = 1$ with energy $E = \tfrac12(x^2 + v^2) = 0.5$ forever:

| steps | Euler x | Euler energy | RK4 x | RK4 energy |
|---|---|---|---|---|
| 63 | 1.365551 | 0.932765 | 1.000000 | 0.500000 |
| 628 | 1.031929 | 0.532439 | 1.000000 | 0.500000 |

Euler gains energy every step: each straight step along the circle's tangent lands slightly outside it, growing the radius by $\sqrt{1 + h^2}$. RK4 with just 63 steps beats Euler with 628.

### Output (`io/`)
`TrajectoryCSV.write(trajectory, path)` saves a run as a CSV (`t,x,v,...`, 6 decimals), so later parts can be tested without running the solver.

## Part 2: the parser

### Step 1: the tokenizer (`tokenizer/`) ✅
Before anything can understand an equation, the text is chopped into **tokens**, the "words" of the maths. Each token records its kind, its text, and the column it started at (so error messages can point at the exact mistake).

```
x_1' = 2.5x\cdot y   →   NAME(x_1) PRIME EQ NUM(2.5) NAME(x) STAR NAME(y) END
```

What it understands:
- numbers (`2`, `9.81`, `.5`); `1.2.3` is rejected
- one-letter names, as in real maths: `xy` means x times y
- subscripts: `x_1`, `k_{12}`, `\omega_0`
- functions (`\sin \cos \tan \exp \ln \sqrt`), Greek letters, `\frac`, `\dot`, `\ddot`, `\pi`
- different spellings of the same thing become one token: `*`, `\cdot` and `\times` are all multiplication; `\left(` and `\right)` are plain brackets
- spacing commands (`\quad`, `\,`, `\;` …) are ignored

Every problem throws a `ParseException` subclass (`exceptions/parsingExceptions/`) carrying the column, e.g. `ERROR col 5: unknown command \foo`.

### Step 2: expression trees (`expressions/`) ✅
A parsed expression is stored as a tree. Operators sit at the branches, numbers and variables at the leaves. Every node can do two things: `eval(values)` computes its number, and `tree()` prints its shape.

There are only four kinds of node:

| Node | Holds | Example |
|---|---|---|
| `Num` | a number | `9.81` |
| `Var` | a variable name (a derivative is just a name with a prime: `theta'`) | `theta` |
| `BinOp` | an operator (`+ - * / ^`) and two children | `(* sigma (- y x))` |
| `Func` | a function name and one child (minus sign in front: `neg`) | `(sin theta)` |

Evaluation runs bottom-up: each node asks its children for their values, then combines them. No node needs to know what kind its children are.

$-\frac{g}{L}\sin\theta - \gamma\dot\theta$ is the tree `(- (* (neg (/ g L)) (sin theta)) (* gamma theta'))`, and with g = 9.81, L = 1, θ = 1, γ = 0.2, θ' = 0.03 it evaluates to −8.260830. An unknown variable or function throws an `EvalException`.

### Step 3: the expression parser (`parser/`) 🔨
Turns the token list into a tree using a **recursive split at the lowest-precedence operator**:

1. Scan the tokens, ignoring anything inside brackets.
2. Find the operator that binds most weakly. It becomes the root.
3. Split the tokens there and parse each side the same way, until only single numbers and names are left.

Levels are checked weakest first:

| # | Level | Which one to split at |
|---|---|---|
| 1 | `+` `-` | rightmost, so `a-b-c` = `(a-b)-c` |
| 2 | `*` `/` (`\cdot`, `\times`) | rightmost |
| 3 | implicit multiplication (`2x`, `x(\rho-z)`, `\frac{g}{L}\sin\theta`) | rightmost gap |
| 4 | minus sign in front (`-x`) | — |
| 5 | `^` | leftmost, so `2^{3^2}` = `2^{(3^2)}` |
| 6 | brackets around everything | strip them |
| 7 | commands (`\frac`, `\sqrt`, `\sin`, Greek letters) | — |
| 8 | a single number or name | becomes a leaf |

Levels 1–5 are done. An operator with nothing on one side is reported with its column: `x+` gives `Missing expression after '+'`.

### Next steps
1. Finish the parser: brackets, commands, and primes on names (`\theta'`)
2. Line classifier: decides whether a line is an equation, a constant or a starting value

## Build and run
Java 21, no external libraries yet.
```bash
javac -d out $(find . -name "*.java")
java -cp out analytictestcases.Spring
```

## Project layout
```
core/                 the contracts: ODESystem, Trajectory
solver/               Integrator interface, Euler, RK2, RK4, Helper (array maths)
io/                   TrajectoryCSV
tokenizer/            Token, TokenKind, Tokenizer, TokenizerHelper
expressions/          Node, Num, Var, BinOp, Func
parser/               Parser, Helper (the split scanners)
exceptions/           parsingExceptions/ and evaluationExceptions/
analytictestcases/    equations with exact answers, used to verify the solvers
xProblemFormulations/ the build guide and each part's brief
```

## Next
- Finish Part 2 (the parser), then Part 3 (the glue): LaTeX lines in, CSV out, from the command line
- One `ExplicitRK` integrator driven by a Butcher tableau, replacing the three hand-written ones
- More integrator families: adaptive RK45, Velocity Verlet (symplectic), Backward Euler (implicit)
- Parts 4 and 5: the API server and the Desmos-style web page
