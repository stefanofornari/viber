# Viber User Stories Index

This index lists the user stories derived from `stories/scope.md`.

## Domains

### persistence

| ID | Title | Status |
|----|-------|--------|
| [US-000002](persistence/US-000002/US-000002.md) | Save Chats at Every Change and Restore Them at Startup | DONE |
| [US-000131](persistence/US-000131/US-000131.md) | Load saved chats gradually | WIP |
| [US-000132](persistence/US-000132/US-000132.md) | Load collapsed chats when expanded | WIP |
| [US-000133](persistence/US-000133/US-000133.md) | Read saved chats off the UI thread | TODO |

### ui

| ID | Title | Status |
|----|-------|--------|
| [US-000003](ui/US-000003/US-000003.md) | Text-based Conversation Rendering | DONE |
| [US-000006](ui/US-000006/US-000006.md) | CLI Interface | DONE |
| [US-000009](ui/US-000009/US-000009.md) | NetBeans Module | TODO |
| [US-000012](ui/US-000012/US-000012.md) | Streaming CLI Rendering | DONE |
| [US-000015](ui/US-000015/US-000015.md) | CLI-triggered JavaFX Conversation Rendering | DONE |
| [US-000018](ui/US-000018/US-000018.md) | ViberFX Standalone Application Entry Point | DONE |
| [US-000019](ui/US-000019/US-000019.md) | GUI Prompt Input Area | DONE |
| [US-000020](ui/US-000020/US-000020.md) | New Chat GUI Action | DONE |
| [US-000021](ui/menu/US-000021/US-000021.md) | Actor Selection Menu | DONE |
| [US-000022](ui/menu/US-000022/US-000022.md) | Actor Settings Configuration | TODO |
| [US-000060](ui/US-000060/US-000060.md) | Radial Workflow Mode Selector | DONE |
| [US-000063](ui/US-000063/US-000063.md) | Status Line with Project Name and Base Directory | DONE |
| [US-000081](ui/menu/US-000081/US-000081.md) | Quit Application with Keyboard Shortcut and Menu Item | DONE |
| [US-000082](ui/menu/US-000082/US-000082.md) | About Dialog | DONE |
| [US-000083](ui/US-000083/US-000083.md) | Preserve Conversation Context When Switching Activities | DONE |
| [US-000085](ui/prompt-history/US-000085/US-000085.md) | Persist Prompt History to Disk | DONE |
| [US-000087](ui/prompt-history/US-000087/US-000087.md) | Navigate Prompt History with Ctrl+Arrow Keys in ViberFX | DONE |
| [US-000097](ui/US-000097/US-000097.md) | SoundPlayer Core Service | DONE |
| [US-000098](ui/US-000098/US-000098.md) | Sound Settings Persistence | DONE |
| [US-000099](ui/menu/US-000099/US-000099.md) | Sound Settings Panel | DONE |
| [US-000100](ui/US-000100/US-000100.md) | Sound Notification on LLM Round-Trip Completion | DONE |
| [US-000101](ui/breadcrumbs/US-000101/US-000101.md) | Show the Conversation and Chat Breadcrumbs | DONE |
| [US-000102](ui/breadcrumbs/US-000102/US-000102.md) | Navigate the Chats with the Breadcrumbs | DONE |
| [US-000104](ui/prompt-actions/US-000104/US-000104.md) | Act on the Chat with Buttons Next to the Prompt | DONE |
| [US-000106](ui/menu/US-000106/US-000106.md) | Open the User Story Search from the Uzzo Menu | DONE |
| [US-000107](ui/menu/US-000107/US-000107.md) | Filter the Stories by Typing Text | DONE |
| [US-000108](ui/menu/US-000108/US-000108.md) | Open and Save a Picked Story in the Editor | DONE |
| [US-000109](ui/menu/US-000109/US-000109.md) | See the Domain of a Story in the Editor | DONE |
| [US-000110](ui/menu/US-000110/US-000110.md) | Start a New User Story from the Uzzo Menu | DONE |
| [US-000111](ui/menu/US-000111/US-000111.md) | Save a New Story into Its Domain | DONE |
| [US-000124](ui/US-000124/US-000124.md) | Store Settings in the XDG Config Directory, Isolated from Tests | DONE |

### ui/chat

| ID | Title | Status |
|----|-------|--------|
| [US-000014](ui/chat/US-000014/US-000014.md) | JavaFX Conversation Output Rendering | DONE |
| [US-000030](ui/chat/US-000030/US-000030.md) | Tool Invocation and Execution Result Rendering | DONE |
| [US-000042](ui/chat/US-000042/US-000042.md) | Scroll Chat Content with the Mouse Wheel | DONE |
| [US-000043](ui/chat/US-000043/US-000043.md) | Scroll Focused Chat Content with the Keyboard | TODO |
| [US-000061](ui/chat/US-000061/US-000061.md) | Close and Archive a Chat | TODO |
| [US-000062](ui/chat/US-000062/US-000062.md) | Confirm and Forget a Chat | WIP |
| [US-000077](ui/chat/US-000077/US-000077.md) | Chat Activity Indicator in the Chat Tab | DONE |
| [US-000078](ui/chat/US-000078/US-000078.md) | Confirm and Stop an Active Chat Response | DONE |
| [US-000079](ui/chat/US-000079/US-000079.md) | Stop a Tool-Mediated Chat Interaction | DONE |
| [US-000084](ui/chat/US-000084/US-000084.md) | Show a New Messages Indicator When Scrolled Up | DONE |
| [US-000115](ui/chat/US-000115/US-000115.md) | Copy a Message from Its Pane | DONE |
| [US-000116](ui/chat/US-000116/US-000116.md) | Choose the Message Order of Chats in Settings | DONE |
| [US-000117](ui/chat/US-000117/US-000117.md) | Follow New Messages at the Newest End of the Chat | DONE |
| [US-000118](ui/chat/US-000118/US-000118.md) | Jump to the Oldest End of a Chat in the Canvas | DONE |
| [US-000125](ui/chat/US-000125/US-000125.md) | Open a Story from Its Code in a Message | DONE |
| [US-000126](ui/chat/US-000126/US-000126.md) | Open a Story from a Code in Code Blocks and Tool Results | DONE |

### ui/chat-canvas

| ID | Title | Status |
|----|-------|--------|
| [US-000121](ui/chat-canvas/US-000121/US-000121.md) | Show a Subtle Background Pattern on the Chat Canvas | DONE |
| [US-000122](ui/chat-canvas/US-000122/US-000122.md) | Choose the Chat Canvas Background Pattern in Settings | DONE |

### ui/usage

| ID | Title | Status |
|----|-------|--------|
| [US-000112](ui/usage/US-000112/US-000112.md) | Show the Selected Chat Usage Below the Radial Selector | DONE |
| [US-000113](ui/usage/US-000113/US-000113.md) | Show Context Consumption as a Progress Bar on Each Chat | DONE |
| [US-000114](ui/usage/US-000114/US-000114.md) | Refresh the Model Context Windows from LiteLLM | DONE |
| [US-000123](ui/usage/US-000123/US-000123.md) | Show the Model Name in the Selected Chat Usage | DONE |

### actor

| ID | Title | Status |
|----|-------|--------|
| [US-000007](actor/US-000007/US-000007.md) | Hello World Viber | DONE |
| [US-000008](actor/US-000008/US-000008.md) | LangChain4j Actor | DONE |
| [US-000010](actor/US-000010/US-000010.md) | Streaming Actor Contract and LangChain4j Streaming | DONE |
| [US-000011](actor/US-000011/US-000011.md) | Reasoning Message Capture and Rendering | DONE |
| [US-000013](actor/US-000013/US-000013.md) | Token Usage Capture | DONE |
| [US-000024](actor/US-000024/US-000024.md) | Interaction Mode and Tool Policy Enforcement | TODO |
| [US-000025](actor/US-000025/US-000025.md) | CLI Human-in-the-Middle Confirmation | TODO |
| [US-000026](actor/US-000026/US-000026.md) | JavaFX Human-in-the-Middle Confirmation | TODO |
| [US-000027](actor/US-000027/US-000027.md) | FileSystemTools Unrestricted Execution | DONE |
| [US-000028](actor/US-000028/US-000028.md) | FileSystemTools Policy-Enforced Execution | CLOSED |
| [US-000029](actor/US-000029/US-000029.md) | Standalone CLI FileSystemTools Integration | CLOSED |
| [US-000080](actor/US-000080/US-000080.md) | Default Skills for Scope/Story/Code Agents | DONE |

### development

  | ID | Title | Status |
  |----|-------|--------|
  | [US-000005](development/US-000005/US-000005.md) | Embeddable JavaFX Component | DONE |
  | [US-000016](development/US-000016/US-000016.md) | Dev Mode Conversation Editor | DONE |
  | [US-000017](development/US-000017/US-000017.md) | Dev Mode CLI Flag | DONE |
  | [US-000023](development/US-000023/US-000023.md) | Embeddable JavaFX Component via FXML | DONE |
  | [US-000040](development/US-000040/US-000040.md) | Dev Mode AskTools Menu Button | DONE |
  | [US-000041](development/US-000041/US-000041.md) | Dev Mode AskTools JSON Validation and Error Handling | DONE |

### scope

  | ID | Title | Status |
  |----|-------|--------|
  | [US-000031](scope/US-000031/US-000031.md) | ScopeActor | DONE |
  | [US-000032](scope/US-000032/US-000032.md) | CLI AskTools | WIP |
  | [US-000033](scope/US-000033/US-000033.md) | GUI AskTools | DONE |
  | [US-000034](scope/US-000034/US-000034.md) | CLI Integration: ScopeAgent Selection | TODO |
  | [US-000035](scope/US-000035/US-000035.md) | GUI Integration: ScopeAgent Option | DONE |
  | [US-000036](scope/US-000036/US-000036.md) | Conversation History Maintenance in Scoping Phase | DONE |
  | [US-000037](scope/US-000037/US-000037.md) | CLI Scoping Phase Indication | TODO |
  | [US-000038](scope/US-000038/US-000038.md) | Next Steps Suggestion After Scoping Phase | BLOCKED |
  | [US-000039](scope/US-000039/US-000039.md) | Return to Normal Operation After Scoping Phase | TODO |

### story

  | ID | Title | Status |
  |----|-------|--------|
  | [US-000044](story/US-000044/US-000044.md) | StoryActor | DONE |
  | [US-000047](story/US-000047/US-000047.md) | CLI Integration: StoryActor Selection | TODO |
  | [US-000048](story/US-000048/US-000048.md) | GUI Integration: StoryActor Option | DONE |
  | [US-000049](story/US-000049/US-000049.md) | Conversation History Maintenance in Story Generation Phase | DONE |
  | [US-000050](story/US-000050/US-000050.md) | CLI Story Generation Phase Indication | TODO |
  | [US-000051](story/US-000051/US-000051.md) | Next Steps Suggestion After Story Generation Phase | BLOCKED |
  | [US-000052](story/US-000052/US-000052.md) | Return to Normal Operation After Story Generation Phase | TODO |

### code

| ID | Title | Status |
|----|-------|--------|
| [US-000053](code/US-000053/US-000053.md) | CodingActor | DONE |
| [US-000054](code/US-000054/US-000054.md) | GUI Integration: CodingActor Option | DONE |
| [US-000055](code/US-000055/US-000055.md) | CLI Integration: CodingActor Selection | TODO |
| [US-000056](code/US-000056/US-000056.md) | GUI Integration: Return to Normal Operation After Coding Phase | DONE |
| [US-000057](code/US-000057/US-000057.md) | CLI Integration: Return to Normal Operation After Coding Phase | TODO |
| [US-000058](code/US-000058/US-000058.md) | CLI Coding Phase Indication | TODO |
| [US-000059](code/US-000059/US-000059.md) | Conversation History Maintenance in Coding Phase | WIP |

### storyeditor

The `UserStoryEditor` control and its stories live in [ste-fx-controls](https://github.com/stefanofornari/ste-fx-controls/tree/main/uzz/stories/user-story-editor).

| ID | Title | Status |
|----|-------|--------|
| [US-000069](storyeditor/US-000069/US-000069.md) | Load and Save Story Files | DONE |
| [US-000075](storyeditor/US-000075/US-000075.md) | UserStoryEditor in the Manual Actor Dev Mode Window | DONE |

### mcp

| ID | Title | Status |
|----|-------|--------|
| [US-000088](mcp/US-000088/US-000088.md) | Discover an MCP Server and Establish Startup Tool Availability | DONE |
| [US-000089](mcp/US-000089/US-000089.md) | Choose an MCP Server | DONE |
| [US-000090](mcp/US-000090/US-000090.md) | Register Viber and Report an MCP Grant or Registration Failure | DONE |
| [US-000091](mcp/US-000091/US-000091.md) | Replace Built-In Actor Tools with MCP Server Tools | DONE |
| [US-000092](mcp/US-000092/US-000092.md) | Render MCP Tool Calls and Results | DONE |
| [US-000093](mcp/US-000093/US-000093.md) | Stay Disconnected When the MCP Server Is Lost | DONE |
| [US-000094](mcp/US-000094/US-000094.md) | Reconnect to an MCP Server | DONE |
| [US-000095](mcp/US-000095/US-000095.md) | Show MCP Connection Status | DONE |
| [US-000096](mcp/US-000096/US-000096.md) | End the MCP Session at Viber Exit | DONE |
| [US-000103](mcp/US-000103/US-000103.md) | Connect to an MCP Server Given on the Command Line | DONE |
| [US-000105](mcp/US-000105/US-000105.md) | Connect to a Fixed URL from the Connection Dialog | DONE |
| [US-000129](mcp/US-000129/US-000129.md) | Enable Maven Builds from the Settings Panel | DONE |
| [US-000130](mcp/US-000130/US-000130.md) | Handle a Denied or Unsupported Maven Grant | DONE |

### project

| ID | Title | Status |
|----|-------|--------|
| [US-000119](project/US-000119/US-000119.md) | Start Viber on a Project Given with --project | DONE |
| [US-000120](project/US-000120/US-000120.md) | Register with the MCP Server on the Project Directory | DONE |
| [US-000127](project/US-000127/US-000127.md) | Open Another Project in a New Window | DONE |

## Scope Reference

- [Scope Overview](scope.md)
- [UzzoMCP Feature Scope](mcp/scope.md)
- [Projects Scope](project/scope.md)
- [Chat Persistence Scope](persistence/scope.md)
- [Responsive Loading of Saved Chats](persistence/loading/scope.md)
- [UI Feature Scope: Radial Phase Selector, Status Line, Prompt History, and Sound Notification](ui/scope.md)
- [Chat Feature Scope: Scrolling, Tab Lifecycle, Conversation Interruption, and Message Actions](ui/chat/scope.md)
- [Canvas Background Pattern Scope](ui/chat-canvas/scope.md)
- [Prompt History Feature Scope](ui/prompt-history/scope.md)
- [Prompt Actions Feature Scope](ui/prompt-actions/scope.md)
- [Scope Phase Feature](scope/scope.md)
- [Story Phase Feature](story/scope.md)
- [Coding Phase Feature](code/scope.md)
- [UserStoryEditor Control Feature](storyeditor/scope.md)
- [Scope Agent Integration](scope-agent-integration.md)
- [Coding Standard](project/coding_standard.md)
- [Development Framework](project/development_framework.md)

### Keywords
- index
- user-stories
- viber
