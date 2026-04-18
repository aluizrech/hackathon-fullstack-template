# 🛠️ Development Notes

## 🧭 Process

* Development followed a **“freestyle” approach**, rather than a strict, requirement-driven implementation.

### Workflow Used

1. Used an **architect prompt template**
2. Added task-specific requirements into the template
3. Asked ChatGPT to **generate a prompt for Claude CLI**
4. Used the generated prompt in **Claude CLI to produce the code**

---

## ⚠️ Difficulties

* **Starting point challenge**
  Defining the *right initial prompt* and properly understanding the requirement context was difficult.

* **WebSocket issues**
  The hardest part was making **socket notifications work correctly**.
  Silent bugs made it especially difficult to craft effective debugging prompts.

---

## ⏭️ Improvements for Next Time

### 🧱 Project Setup

* Started from a completely empty Vue project
  → Next time, use a **predefined template** with:

    * UI components
    * Better default styling
    * More consistent structure

### 🧠 Development Approach

* Freestyle development was **not ideal**

#### Planned Improved Workflow:

1. Take the requirements file
2. Ask AI to **break it into sequential user stories**
3. Convert stories into **smaller tasks**
4. Use those tasks to **generate targeted development prompts**

---

## 🚀 What Went Well

* ✅ Entire application was created **without manually writing or editing code**
* ✅ Achieved a **100% prompt-driven development process**
* ✅ Despite the approach, delivered a **functional and decent application**

---

## ❌ Trade-offs

* Skipped writing tests to:

    * Save time
    * Reduce token usage
