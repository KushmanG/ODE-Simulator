# ODE Simulator

Type a differential equation in LaTeX, get a video of it.

```
\ddot{\theta} = -\frac{g}{L}\sin\theta - \gamma\dot{\theta},
\quad g = 9.81,\ L = 1,\ \gamma = 0.2,\ \theta(0) = 1,\ \dot{\theta}(0) = 0
```
→ an MP4 of the pendulum's motion and its phase portrait.

The project is built in independent parts. Each part takes one thing in and hands one thing out, so it can be built and tested on its own:

| Part | Takes in | Hands out | Status |
|---|---|---|---|
| 1. Solver | an `ODESystem` | a `Trajectory` (every variable at every time step) | ✅ done |
| 2. Renderer | a `Trajectory` | picture frames | next |
| 3. Encoder | frames | an MP4 file | planned |
| 4. Parser | a LaTeX string | equations, constants, start values | planned |
| 5. Glue | parsed equations | an `ODESystem` | planned |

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
analytictestcases/    equations with exact answers, used to verify the solvers
Problem Formulations/ the build guide and each part's brief
```

## Next
- One `ExplicitRK` integrator driven by a Butcher tableau, replacing the three hand-written ones
- More integrator families: adaptive RK45, Velocity Verlet (symplectic), Backward Euler (implicit)
- Part 2: the renderer
