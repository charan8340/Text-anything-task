# Leaderboard Ranking Script

The task reads a Excel file, applies the required tie-breakers, sorts the players correctly, and prints the sorted output and also exports the final ranked results into a new Excel file .

---

## Question: Provide a rationale as to what other criterion may be used as a further tiebreaker

1. may be calculate the efficeiny = points scored / amount spent.
2. countback system with the amount spent. 


## Tie Breakers Used
1. **Total Points**  
   Team with high score gets high rank.

2. **Amount Spent**  
   If total points are equal, the player who spent **less** ranks higher.

3. **Countback System**  
   If still tied, compare:
   - Highest score across all rounds  
   - If tied, compare how many times that highest score occurred  
   - Then second highest score, its frequency  
   - Continue until tie is resolved

4. **Alphabetical Order**  
   Final fallback if everything is still equal.

---

## What This Script Does
- Reads the leaderboard `.xlsx` file  
- Extracts the top table (even if two tables exist)  
- Cleans all scores (`DQ`, `-`, blank → `0`)  
- Cleans all spend values (`$`, `,`, `m`, parentheses, etc.)  
- Applies all tie-breakers in the correct order  
- Sorts the players  
- Prints the ranked leaderboard  
- Exports the final results as `result_sorted.xlsx`

---

## Installation

```bash
python3 -m venv venv
source venv/bin/activate

pip install pandas openpyxl
python3 sort.py
```
---
