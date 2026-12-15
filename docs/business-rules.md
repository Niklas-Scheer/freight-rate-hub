# Business rules

## Rate model
A rate covers one port-to-port route, equipment type, carrier and inclusive validity window. UN/LOCODE values are syntactically checked (not validated against an actual location registry). Validity refers to the requested departure date. The MVP supports 20' dry (1 TEU), 40' dry and 40' high cube (2 TEU). Transit days are indicative. The model does not infer a carrier's real service terms.

Base freight is quoted per container. Fixed charges have an explicit amount, currency and basis. Charge codes must be unique within a rate (case-insensitive). Charge code OCEAN is reserved for the base charge. Each external reference identifies one immutable source/version. Identical reimports reuse that ID; changed data with the same reference returns 409. Different references are separate rates, even if validity overlaps. A user retires obsolete rates; the MVP has no automated supersession or precedence model.

## Pricing
For each line, units are determined by the charge basis, multiplied by the source amount and the supplied FX rate (EUR per unit of source currency). Round each converted line HALF_UP to cents; sum the rounded lines. EUR uses a fixed FX of 1. Missing non-EUR FX prevents calculating that offer, and the comparison reports why it was skipped. The markup is a percentage of purchase cost; calculate and round it once, then add it to purchase cost. It is not a gross margin percentage. No VAT, duty, inland transport, percentage surcharges, minimum charge or weight-based pricing is included.

Example: three 40' HC containers, base USD 1,800 per container, BAF USD 125 per TEU, document fee EUR 50 per shipment, USD FX 0.92, markup 10%:

| Line | Quantity | EUR |
|---|---:|---:|
| Ocean freight | 3 | 4,968.00 |
| BAF | 6 | 690.00 |
| DOC | 1 | 50.00 |
| Purchase cost | | 5,708.00 |
| Markup | | 570.80 |
| Selling price | | 6,278.80 |

## Quotation lifecycle
Compare active matching rates sorted by purchase cost. Saving revalidates the selected rate under a database row lock and recalculates on the server; a retired or mismatching rate cannot be saved. Store the complete original rate, request (including FX inputs), pricing lines and creation timestamp as a JSON snapshot. Later retirement does not modify existing quotations. A quote is not a booking or binding carrier offer.

## Import
CSV is a documented fixed-format UTF-8 template with comma delimiter; BAF is in base currency per container, THC fields are EUR per container, DOC is EUR per shipment. The template is a demo contract, not universal carrier semantics. Carrier API data and AI output use the shared rate DTO. The AI reference uses source-text hash and output row position; reordered/different output can conflict and requires review. It is not a guarantee of semantic deduplication. No import is persisted before approval; the rate service independently validates submissions. A user must compare the entire candidate to the original source, including possible omitted surcharges.
