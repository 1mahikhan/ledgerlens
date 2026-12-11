import argparse
import csv
import random
from pathlib import Path

# made-up rows in the style of real card and bank exports, so the live demo has a usable model
# before real labeled data exists. the merchants repeat between the train and test split,
# so the accuracy printed after training on this file says nothing about real statements
MERCHANTS = {
    "GROCERIES": ["TRADER JOE'S", "WHOLE FOODS MARKET", "KEY FOOD SUPERMARKET", "C-TOWN SUPERMARKET",
                  "STOP & SHOP", "FOOD BAZAAR", "ALDI", "WEGMANS", "SHOPRITE", "FAIRWAY MARKET",
                  "H MART", "COSTCO WHSE", "INSTACART"],
    "DINING": ["CHIPOTLE", "STARBUCKS", "BLUE BOTTLE COFFEE", "SHAKE SHACK", "MCDONALD'S", "SWEETGREEN",
               "DUNKIN", "JOE'S PIZZA", "HALAL GUYS", "PANERA BREAD", "DOORDASH", "UBER EATS",
               "GRUBHUB", "CAVA", "TACO BELL"],
    "TRANSPORT": ["MTA NYCT PAYGO", "MTA*NYCT OMNY", "UBER *TRIP", "LYFT *RIDE", "CITI BIKE",
                  "NJ TRANSIT", "LIRR TICKET", "SHELL OIL", "EXXONMOBIL", "AMTRAK", "E-ZPASS NY"],
    "RENT": ["RENT PAYMENT", "ZELLE TO LANDLORD", "APARTMENTS.COM RENT", "BILT RENT", "PROPERTY MGMT RENT",
             "AVAIL RENT PAYMENT"],
    "UTILITIES": ["CON EDISON", "NATIONAL GRID", "VERIZON WIRELESS", "T-MOBILE", "SPECTRUM",
                  "OPTIMUM", "AT&T BILL", "MINT MOBILE", "PSEG LONG ISLAND"],
    "SHOPPING": ["AMAZON MKTPL", "AMZN MKTP US", "BEST BUY", "TARGET", "WALMART.COM", "UNIQLO",
                 "H&M", "NIKE.COM", "IKEA", "MACY'S", "EBAY", "ETSY", "APPLE STORE"],
    "ENTERTAINMENT": ["NETFLIX.COM", "SPOTIFY USA", "HULU", "DISNEY PLUS", "AMC THEATRES",
                      "STEAM GAMES", "PLAYSTATION NETWORK", "TICKETMASTER", "YOUTUBE PREMIUM",
                      "REGAL CINEMAS", "AUDIBLE"],
    "HEALTH": ["CVS/PHARMACY", "WALGREENS", "DUANE READE", "PLANET FITNESS", "CITYMD URGENT CARE",
               "QUEST DIAGNOSTICS", "ONE MEDICAL", "LENSCRAFTERS", "EQUINOX", "ZOCDOC"],
    "EDUCATION": ["CUNY TUITION", "BARNES & NOBLE COLLEGE", "PEARSON EDUCATION", "CHEGG", "COURSERA",
                  "UDEMY", "MCGRAW HILL", "QUIZLET", "COLLEGE BOARD", "LEETCODE"],
    "INCOME": ["PAYROLL DIRECT DEP", "DIRECT DEPOSIT ADP", "GUSTO PAY", "VENMO CASHOUT",
               "IRS TREAS TAX REF", "INTEREST PAYMENT", "PAYCHEX PAYROLL", "STRIPE PAYOUT"],
    "TRANSFER": ["PAYMENT THANK YOU", "AUTOPAY PAYMENT", "ONLINE TRANSFER TO SAV", "ZELLE TO",
                 "VENMO PAYMENT", "TRANSFER FROM CHK", "CASH APP*TRANSFER", "PAYPAL TRANSFER"],
    "OTHER": ["ATM WITHDRAWAL", "USPS PO", "NYC DOF PARKING TICKET", "LAUNDROMAT", "CHECK #",
              "SERVICE FEE", "FOREIGN TRANSACTION FEE", "DMV NY", "UPS STORE", "BANK FEE"],
}

PREFIXES = ["", "", "", "POS ", "SQ *", "TST* ", "DEBIT CARD PURCHASE ", "PURCHASE AUTHORIZED ON "]
PLACES = ["NEW YORK NY", "BROOKLYN NY", "QUEENS NY", "BRONX NY", "JERSEY CITY NJ", "", "", ""]
ROWS_PER_CATEGORY = 100
SEED = 7

HERE = Path(__file__).parent


def make_description(merchant, rng):
    parts = [rng.choice(PREFIXES) + merchant]
    if rng.random() < 0.5:
        parts.append(f"#{rng.randint(10, 99999)}")
    place = rng.choice(PLACES)
    if place:
        parts.append(place)
    description = " ".join(parts)
    if rng.random() < 0.3:
        description = description.title()
    return description


def make_rows(rows_per_category=ROWS_PER_CATEGORY, seed=SEED):
    rng = random.Random(seed)
    rows = []
    for category, merchants in MERCHANTS.items():
        for _ in range(rows_per_category):
            rows.append((make_description(rng.choice(merchants), rng), category))
    rng.shuffle(rows)
    return rows


def main():
    parser = argparse.ArgumentParser(description="Write made-up labeled transactions for the demo model")
    parser.add_argument("--out", type=Path, default=HERE / "data" / "demo.csv")
    args = parser.parse_args()

    rows = make_rows()
    with open(args.out, "w", newline="", encoding="utf-8") as f:
        writer = csv.writer(f)
        writer.writerow(["description", "category"])
        writer.writerows(rows)
    print(f"wrote {len(rows)} made-up rows to {args.out}")


if __name__ == "__main__":
    main()
