import pandas as pd
import re

#data cleaning
def normalize_score(v):
    if pd.isna(v):
        return 0
    if isinstance(v, str):
        s = v.strip().upper()
        if s in ("DQ", "-"):
            return 0
        try:
            return int(s)
        except:
            try:
                return int(float(s))
            except:
                return 0
    try:
        return int(v)
    except:
        try:
            return int(float(v))
        except:
            return 0
            
#3 tie break
def countback_key(scores):
    scores_list = list(scores)
    sorted_scores = sorted(scores_list, reverse=True)
    key = []
    used = set()
    for score in sorted_scores:
        if score not in used:
            freq = scores_list.count(score)
            key.append(-score)
            key.append(-freq)
            used.add(score)
    return tuple(key)

#sort order.
def build_sort_key(player):
    return (
        -player["total_points"],
         player["spend"],
         player["countback"],
         player["name"].lower()
    )


#pandas to proces to the file.
def process_leaderboard(path):
    df = pd.read_excel(path, header=0, dtype=object)
    df.columns = [str(c).strip() for c in df.columns]
    empty_rows = df[df.isnull().all(axis=1)].index
    split_index = empty_rows[0] if len(empty_rows) > 0 else len(df)
    df_top = df.iloc[:split_index].copy().reset_index(drop=True)
    df_top.columns = [str(c).strip() for c in df_top.columns]
    player_col_candidates = [c for c in df_top.columns if "player" in c.lower() or "name" in c.lower()]
    player_col = player_col_candidates[0] if player_col_candidates else df_top.columns[0]
    round_cols = [c for c in df_top.columns if str(c).strip().upper().startswith("R")]
    header_tokens = {"player", "pos", "points", "leaderboard", "player name"}
    def looks_like_header(r):
        try:
            v = str(r.get(player_col, "")).strip().lower()
            if v in header_tokens:
                return True
        except:
            pass
        return False
    if df_top.shape[0] > 0:
        df_top = df_top[~df_top.apply(looks_like_header, axis=1)].reset_index(drop=True)
    for c in round_cols:
        df_top[c] = df_top[c].apply(normalize_score)

    # detect totals row using column sums
    totals_row = None
    if round_cols:
        # compute column sums (integers)
        col_sums = {c: int(pd.to_numeric(df_top[c], errors='coerce').sum()) for c in round_cols}
        # find a row that matches col_sums for all round columns
        totals_idx = None
        for idx, row in df_top.iterrows():
            match = True
            for c in round_cols:
                try:
                    if int(row[c]) != col_sums[c]:
                        match = False
                        break
                except:
                    match = False
                    break
            if match:
                totals_idx = idx
                break
        if totals_idx is not None:
            # store totals_row (canonicalized) and drop from df_top
            r = df_top.iloc[totals_idx]
            totals_row = {c: int(r[c]) for c in round_cols}
            totals_row["Player"] = r.get(player_col, "Points Totals")
            totals_row["Total"] = int(r.get("Total", sum(totals_row[c] for c in round_cols)))
            totals_row["Spent ($m)"] = float(r.get("Spent ($m)", 0.0))
            df_top = df_top.drop(index=totals_idx).reset_index(drop=True)

    # if we didn't detect totals by sums, fallback to name contains 'point'
    if totals_row is None:
        mask = df_top[player_col].astype(str).str.strip().str.lower().str.contains("point")
        if mask.any():
            idx = mask[mask].index[0]
            r = df_top.iloc[idx]
            totals_row = {c: int(r[c]) for c in round_cols} if round_cols else {}
            totals_row["Player"] = r.get(player_col, "Points Totals")
            totals_row["Total"] = int(r.get("Total", 0))
            totals_row["Spent ($m)"] = float(r.get("Spent ($m)", 0.0))
            df_top = df_top.drop(index=idx).reset_index(drop=True)

    # continue with previous logic: detect total/spend columns, coerce, etc.
    total_candidates = [c for c in df_top.columns if c.strip().lower() in ("total", "points", "total points")]
    if total_candidates:
        total_col = total_candidates[0]
    else:
        numeric_counts = {c: pd.to_numeric(df_top[c], errors="coerce").notna().sum() for c in df_top.columns}
        total_col = max(numeric_counts, key=numeric_counts.get)
    spend_candidates = [c for c in df_top.columns if "spend" in c.lower() or "$m" in c.lower() or "spent" in c.lower()]
    spend_col = spend_candidates[0] if spend_candidates else None
    df_top = df_top.rename(columns={total_col: "Total"})
    if spend_col:
        df_top = df_top.rename(columns={spend_col: "Spent ($m)"})
    else:
        df_top["Spent ($m)"] = 0.0
    df_top["Total"] = pd.to_numeric(df_top["Total"], errors="coerce").fillna(0).astype(int)
    def clean_spend(x):
        if pd.isna(x):
            return 0.0
        s = str(x).strip()
        s = re.sub(r'[$,]', '', s)
        s = re.sub(r'[mM]\b', '', s).strip()
        if s == "":
            return 0.0
        try:
            return float(s)
        except:
            m = re.search(r'[-+]?[0-9]*\.?[0-9]+', s)
            return float(m.group(0)) if m else 0.0
    df_top["Spent ($m)"] = df_top["Spent ($m)"].apply(clean_spend)

    # build players list (totals_row already removed)
    players = []
    for _, row in df_top.iterrows():
        scores = [row[c] for c in round_cols] if round_cols else []
        name = row.get(player_col, "")
        if pd.isna(name) or name is None:
            name = f"Player_{_}"
        player = {
            "name": str(name),
            "scores": scores,
            "total_points": int(row["Total"]),
            "spend": float(row["Spent ($m)"]),
            "countback": countback_key(scores)
        }
        players.append(player)

    players.sort(key=build_sort_key)

    # attach totals_row for later export (not used for sorting)
    return players, round_cols, totals_row


#creating new excel for the sorted result.
def get_excel(players, round_cols, totals_row=None, filename="result_sorted.xlsx"):
    main_rows = []
    for idx, p in enumerate(players, start=1):
        row = {"Rank": idx, "Player": p["name"], "Spend ($m)": p["spend"]}
        for i, score in enumerate(p["scores"]):
            if i < len(round_cols):
                row[round_cols[i]] = score
        row["TotalPoints"] = p["total_points"]
        main_rows.append(row)

    # append totals_row at the end if present (ensure it matches column order)
    if totals_row:
        tot = {"Rank": len(main_rows) + 1,
               "Player": totals_row.get("Player", "Points Totals"),
               "Spend ($m)": totals_row.get("Spent ($m)", 0.0)}
        for c in round_cols:
            tot[c] = int(totals_row.get(c, 0))
        tot["TotalPoints"] = int(totals_row.get("Total", 0))
        main_rows.append(tot)

    df_out = pd.DataFrame(main_rows)
    ordered_cols = ["Rank", "Player", "Spend ($m)"] + round_cols + ["TotalPoints"]
    # ensure all columns exist
    for c in ordered_cols:
        if c not in df_out.columns:
            df_out[c] = 0
    df_out = df_out[ordered_cols]
    df_out.to_excel(filename, index=False)
    print(f"\nSorted results exported to: {filename}")


def print_leaderboard(players):
    print("\n===== FINAL SORTED LEADERBOARD =====\n")
    for idx, p in enumerate(players, start=1):
        print(f"{idx}. {p['name']} | Points={p['total_points']} | Spend={p['spend']}")
        
        
if __name__ == "__main__":
    import sys
    path = "leaderboard.xlsx"
    if len(sys.argv) > 1:
        path = sys.argv[1]
    players, round_cols, totals_row = process_leaderboard(path)
    print_leaderboard(players)
    get_excel(players, round_cols, totals_row, "result_sorted.xlsx")

