with open("app/src/main/java/com/example/data/local/ECodePrepopulationData.kt", "r") as f:
    lines = f.readlines()

for i, line in enumerate(lines):
    if "ECode(" in line and not line.strip().endswith(",") and not line.strip().endswith(")") and not line.strip().endswith("),"):
        print(f"Line {i+1} might be missing a comma: {line.strip()}")
        
    if "ECode(" in line and line.strip().endswith(")"):
        # this is the end of the list maybe? Or missing a comma?
        print(f"Line {i+1} ends with ): {line.strip()}")

