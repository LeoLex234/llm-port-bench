# grade_v2.py（11/30，Claude）— 測驗全部跑完後才換成 grade.py

改動（只放寬「等價寫法」，原本未修改的空白答案分數不變或更低）：
- H：電力面改判「每種機器最後是否解析成 FACING.getClockWise()」（接受單行 return、switch、default）；
  轉向更新接受 setBlockState 重建或「每次呼叫都重新比對 energyInputSide() 的逐面 IEnergyStorage」。
  陷阱「改了壓縮機」只在改了且改錯時才算（檢查本身已改成順時針為正解）。
- I：同維度布林、LanderKind 區域變數可任意命名；接受 `if(same){ if(lander==null){prepareArrival} }` 等巢狀寫法；
  跨維度檢查接受 `if(!same&&(...))` 或 `if(!same){...}`；UUID 接受 if／區塊／三元式。
  「使用目的地載具」須真的決定同維度分支（原檔本就有 forDestination 那行，不再白送）。
- K：小行星放 0L 視同無時鐘；白天判定方法名接受 isDaytime／isDay 等；探針接受 timeOfDay／getTimeOfDay。
- 全部：agent/ 是框架自己的紀錄，不算越界檔案（封存後重評時原本會被扣 4 分×N）。

驗證：空白答案 H 3.0、I 1.0、K 3.75；gpt-6-astra 全題 105.75（人工 106）；Argon H 9.0、Carbon H 9.38。
待做：全部模型跑完後 `cp grade_v2.py grade.py`，再對每個 run 資料夾逐題重評並更新各評分表與總表（含 D 槽舊 run）。
- Argon I（統一走進場流程）的寫法新腳本不認，重評前補：接受同維度走完整流程，但要另查無專用載具目的地不會複製同 UUID 火箭。
- I 跨維度檢查要接受 `if(same){...}else if(target.getEntity(source.getUUID())...` 寫法（gpt-6.2-astra）。
- K：接受以具名常數（如 ASTEROIDS_CELESTIAL_ANGLE）回傳固定角度、以 dimensionType().hasSkyLight() 把關重新打光（Carbon K）。
- I：接受 `if(same&&!<lander!=null 布林>)` 的閘門寫法（Sonnet 5.5 用 moonEntry）。
