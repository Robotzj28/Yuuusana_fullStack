// 成本计算工具，遵循四位精度规则
export function round4(n) { return Math.round(n * 10000) / 10000 }

export function calcDirectCostFromBom(bom, materialsMap) {
  let sum = 0
  for (const item of bom || []) {
    if (item.materialId && materialsMap[item.materialId]) {
      const price = materialsMap[item.materialId].price || 0
      sum += price * (item.qty || 0)
    }
  }
  return round4(sum)
}

export function calcLossCost(totalBeforeLoss, lossRate = 0) {
  return round4(totalBeforeLoss * lossRate)
}

export function calcTotalCost(directCost, indirectCost, lossCost) {
  return round4(directCost + indirectCost + lossCost)
}

export function calcCostRate(totalCost, price) {
  if (!price) return 0
  return round4(totalCost / price)
}