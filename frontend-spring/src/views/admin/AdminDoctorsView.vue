<template>
  <div class="page-shell">
    <div class="page-shell__content stack">
      <PageHero eyebrow="Admin / Doctors" title="医生与科室管理" description="医生账号与科室信息管理。">
        <template #actions>
          <button class="button" @click="openDoctorModal()">新增医生</button>
          <button class="button button--secondary" @click="openDepartmentModal()">新增科室</button>
        </template>
      </PageHero>

      <div v-if="errorMessage" class="notice notice--error">{{ errorMessage }}</div>
      <div v-if="successMessage" class="notice notice--success">{{ successMessage }}</div>

      <section class="glass-card panel stack">
        <div class="toolbar">
          <input v-model.trim="filters.search" placeholder="搜索医生姓名 / 工号 / 用户名" />
          <select v-model="filters.department_id">
            <option value="">全部科室</option>
            <option v-for="department in departments" :key="department.id" :value="department.id">{{ department.name }}</option>
          </select>
          <button class="button button--secondary" @click="loadDoctors">搜索</button>
          <button class="button button--ghost" @click="resetDoctorFilters">重置</button>
        </div>

        <table v-if="doctors.length" class="data-table">
          <thead>
            <tr>
              <th>工号</th>
              <th>姓名</th>
              <th>科室</th>
              <th>职称</th>
              <th>邮箱</th>
              <th>状态</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="doctor in doctors" :key="doctor.id">
              <td>{{ doctor.doctor_id }}</td>
              <td>{{ doctor.full_name }}</td>
              <td>{{ doctor.department }}</td>
              <td>{{ doctor.title }}</td>
              <td>{{ doctor.email }}</td>
              <td><StatusBadge :label="doctor.is_active ? '启用' : '禁用'" :tone="doctor.is_active ? 'success' : 'default'" /></td>
              <td>
                <div class="action-stack">
                  <button class="link-button" @click="openDoctorModal(doctor)">编辑</button>
                  <button class="link-button" @click="toggleDoctorStatus(doctor)">
                    {{ doctor.is_active ? '禁用' : '启用' }}
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
        <div v-else-if="loading" class="empty-state">医生数据加载中...</div>
        <div v-else class="empty-state">暂无医生数据。</div>
      </section>

      <section class="glass-card panel stack">
        <div class="panel-head">
          <div>
            <h3>科室列表</h3>
          </div>
        </div>

        <table v-if="departments.length" class="data-table">
          <thead>
            <tr>
              <th>名称</th>
              <th>描述</th>
              <th>排序</th>
              <th>状态</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="department in departments" :key="department.id">
              <td>{{ department.name }}</td>
              <td>{{ department.description || '-' }}</td>
              <td>{{ department.sort_order }}</td>
              <td><StatusBadge :label="department.is_active ? '启用' : '禁用'" :tone="department.is_active ? 'success' : 'default'" /></td>
              <td>
                <div class="action-stack">
                  <button class="link-button" @click="openDepartmentModal(department)">编辑</button>
                  <button class="link-button" @click="toggleDepartmentStatus(department)">
                    {{ department.is_active ? '禁用' : '启用' }}
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </section>
    </div>

    <BaseModal :open="doctorModalOpen" :title="doctorDraft.id ? '编辑医生' : '新增医生'" eyebrow="Doctor Form" @close="doctorModalOpen = false">
      <div class="form-grid">
        <div class="form-grid form-grid--two">
          <div class="field">
            <label>工号</label>
            <input
              v-model.trim="doctorDraft.doctor_id"
              :disabled="Boolean(doctorDraft.id)"
              :class="{ 'field-control--invalid': isDoctorFieldInvalid('doctor_id') }"
              @blur="touchDoctorField('doctor_id')"
            />
            <p class="field-help" :class="{ 'field-help--error': isDoctorFieldInvalid('doctor_id') }">
              {{ doctorFieldMessage('doctor_id') }}
            </p>
          </div>
          <div class="field">
            <label>用户名</label>
            <input
              v-model.trim="doctorDraft.username"
              :disabled="Boolean(doctorDraft.id)"
              :class="{ 'field-control--invalid': isDoctorFieldInvalid('username') }"
              @blur="touchDoctorField('username')"
            />
            <p class="field-help" :class="{ 'field-help--error': isDoctorFieldInvalid('username') }">
              {{ doctorFieldMessage('username') }}
            </p>
          </div>
        </div>
        <div class="form-grid form-grid--two">
          <div class="field">
            <label>邮箱</label>
            <input
              v-model.trim="doctorDraft.email"
              :class="{ 'field-control--invalid': isDoctorFieldInvalid('email') }"
              @blur="touchDoctorField('email')"
            />
            <p class="field-help" :class="{ 'field-help--error': isDoctorFieldInvalid('email') }">
              {{ doctorFieldMessage('email') }}
            </p>
          </div>
          <div class="field">
            <label>姓名</label>
            <input
              v-model.trim="doctorDraft.full_name"
              :class="{ 'field-control--invalid': isDoctorFieldInvalid('full_name') }"
              @blur="touchDoctorField('full_name')"
            />
            <p class="field-help" :class="{ 'field-help--error': isDoctorFieldInvalid('full_name') }">
              {{ doctorFieldMessage('full_name') }}
            </p>
          </div>
        </div>
        <div class="form-grid form-grid--two">
          <div class="field">
            <label>科室</label>
            <select v-model="doctorDraft.department_id">
              <option value="">请选择科室</option>
              <option v-for="department in departments" :key="department.id" :value="department.id">{{ department.name }}</option>
            </select>
          </div>
          <div class="field">
            <label>职称</label>
            <input
              v-model.trim="doctorDraft.title"
              :class="{ 'field-control--invalid': isDoctorFieldInvalid('title') }"
              @blur="touchDoctorField('title')"
            />
            <p class="field-help" :class="{ 'field-help--error': isDoctorFieldInvalid('title') }">
              {{ doctorFieldMessage('title') }}
            </p>
          </div>
        </div>
        <div class="field">
          <label>电话</label>
          <input
            v-model.trim="doctorDraft.phone"
            :class="{ 'field-control--invalid': isDoctorFieldInvalid('phone') }"
            @blur="touchDoctorField('phone')"
          />
          <p class="field-help" :class="{ 'field-help--error': isDoctorFieldInvalid('phone') }">
            {{ doctorFieldMessage('phone') }}
          </p>
        </div>
        <div class="field">
          <label>简介</label>
          <textarea
            v-model.trim="doctorDraft.introduction"
            rows="4"
            :class="{ 'field-control--invalid': isDoctorFieldInvalid('introduction') }"
            @blur="touchDoctorField('introduction')"
          ></textarea>
          <p class="field-help" :class="{ 'field-help--error': isDoctorFieldInvalid('introduction') }">
            {{ doctorFieldMessage('introduction') }}
          </p>
        </div>
        <div v-if="!doctorDraft.id" class="field">
          <label>初始密码</label>
          <input
            v-model.trim="doctorDraft.password"
            type="password"
            :class="{ 'field-control--invalid': isDoctorFieldInvalid('password') }"
            @blur="touchDoctorField('password')"
          />
          <p class="field-help" :class="{ 'field-help--error': isDoctorFieldInvalid('password') }">
            {{ doctorFieldMessage('password') }}
          </p>
        </div>
        <button class="button" :disabled="actionLoading" @click="submitDoctor">
          {{ actionLoading ? '保存中...' : '保存医生信息' }}
        </button>
      </div>
    </BaseModal>

    <BaseModal :open="departmentModalOpen" :title="departmentDraft.id ? '编辑科室' : '新增科室'" eyebrow="Department Form" size="sm" @close="departmentModalOpen = false">
      <div class="form-grid">
        <div class="field">
          <label>名称</label>
          <input v-model.trim="departmentDraft.name" />
        </div>
        <div class="field">
          <label>描述</label>
          <textarea v-model.trim="departmentDraft.description" rows="3"></textarea>
        </div>
        <div class="field">
          <label>排序</label>
          <input v-model.number="departmentDraft.sort_order" type="number" min="0" />
        </div>
        <button class="button" :disabled="actionLoading" @click="submitDepartment">
          {{ actionLoading ? '保存中...' : '保存科室' }}
        </button>
      </div>
    </BaseModal>
  </div>
</template>
<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import PageHero from '@/components/common/PageHero.vue'
import StatusBadge from '@/components/common/StatusBadge.vue'
import BaseModal from '@/components/common/BaseModal.vue'
import { doctorService } from '@/services/http/doctor'
import { departmentService } from '@/services/http/department'
import type { Doctor } from '@/types/doctor'
import type { Department } from '@/types/department'
import {
  getAdminFieldFeedback,
  validateDoctorDraft as validateDoctorFormDraft,
  type AdminFieldKey
} from '@/utils/adminFormValidation'

// 鍖荤敓涓庣瀹ゅ叡鐢ㄤ竴涓鐞嗛〉锛屽洜姝ゆ妸鍒楄〃鐘舵€佸拰寮圭獥鐘舵€侀泦涓淮鎶ゃ€?
const loading = ref(false)
const actionLoading = ref(false)
const errorMessage = ref('')
const successMessage = ref('')
const doctors = ref<Doctor[]>([])
const departments = ref<Department[]>([])
const doctorModalOpen = ref(false)
const departmentModalOpen = ref(false)

// 杩囨护鏉′欢浼氱洿鎺ヤ紶缁欏尰鐢熷垎椤垫帴鍙ｏ紱鏈€夋嫨绉戝鏃朵紶 undefined銆?
const filters = reactive({
  search: '',
  department_id: '' as number | ''
})

// 鍖荤敓寮圭獥澶嶇敤鑽夌瀵硅薄锛宨d 涓?0 琛ㄧず鏂板鍖荤敓銆?
const doctorDraft = reactive({
  id: 0,
  doctor_id: '',
  username: '',
  password: '',
  email: '',
  full_name: '',
  department_id: '' as number | '',
  title: '',
  introduction: '',
  phone: ''
})

const doctorFormFields: AdminFieldKey[] = [
  'doctor_id',
  'username',
  'email',
  'full_name',
  'title',
  'phone',
  'introduction',
  'password'
]

const doctorTouched = reactive<Partial<Record<AdminFieldKey, boolean>>>({})

// 绉戝寮圭獥涔熷鐢ㄨ崏绋垮璞★紝鏂板鍜岀紪杈戦€氳繃 id 鍖哄垎銆?
const departmentDraft = reactive({
  id: 0,
  name: '',
  description: '',
  sort_order: 0
})

const resetMessages = () => {
  errorMessage.value = ''
  successMessage.value = ''
}

const resolveValidationError = (error: unknown, fallback: string): string => {
  if (!(error instanceof Error)) {
    return fallback
  }
  const details = (error as Error & { details?: { fields?: Record<string, string> } }).details
  const fields = details?.fields
  if (fields) {
    const firstMessage = Object.values(fields)[0]
    if (firstMessage) {
      return firstMessage
    }
  }
  return error.message || fallback
}

const doctorFieldValue = (field: AdminFieldKey): string => String(doctorDraft[field as keyof typeof doctorDraft] ?? '')

const touchDoctorField = (field: AdminFieldKey): void => {
  doctorTouched[field] = true
}

const resetDoctorTouched = (): void => {
  doctorFormFields.forEach((field) => {
    doctorTouched[field] = false
  })
}

const touchAllDoctorFields = (): void => {
  doctorFormFields
    .filter((field) => field !== 'password' || !doctorDraft.id)
    .forEach(touchDoctorField)
}

const doctorFieldMessage = (field: AdminFieldKey): string => {
  return getAdminFieldFeedback(field, doctorFieldValue(field), Boolean(doctorTouched[field])).message
}

const isDoctorFieldInvalid = (field: AdminFieldKey): boolean => {
  return getAdminFieldFeedback(field, doctorFieldValue(field), Boolean(doctorTouched[field])).invalid
}

const loadDepartments = async (): Promise<void> => {
  // 绉戝涓嬫媺鍜岀瀹ゅ垪琛ㄥ叡鐢ㄨ繖涓€浠芥暟鎹紝淇濊瘉鍖荤敓缂栬緫寮圭獥涓殑閫夐」瀹炴椂鏇存柊銆?
  const response = await departmentService.getDepartments({ page: 1, page_size: 100 })
  departments.value = response.items
}

const loadDoctors = async (): Promise<void> => {
  // 
  loading.value = true
  resetMessages()
  try {
    const response = await doctorService.getDoctors({
      page: 1,
      page_size: 200,
      search: filters.search || undefined,
      department_id: filters.department_id || undefined
    })
    doctors.value = response.items
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '鑾峰彇鍖荤敓鍒楄〃澶辫触'
  } finally {
    loading.value = false
  }
}

const resetDoctorFilters = (): void => {
  filters.search = ''
  filters.department_id = ''
  void loadDoctors()
}

const openDoctorModal = (doctor?: Doctor): void => {
  // 缂栬緫鏃跺洖濉尰鐢熻祫鏂欙紝鏂板鏃舵竻绌鸿崏绋垮苟绛夊緟绠＄悊鍛橀€夋嫨绉戝銆?
  if (doctor) {
    doctorDraft.id = doctor.id
    doctorDraft.doctor_id = doctor.doctor_id
    doctorDraft.username = doctor.username
    doctorDraft.password = ''
    doctorDraft.email = doctor.email
    doctorDraft.full_name = doctor.full_name
    doctorDraft.department_id = doctor.department_id
    doctorDraft.title = doctor.title
    doctorDraft.introduction = doctor.introduction
    doctorDraft.phone = doctor.phone || ''
  } else {
    doctorDraft.id = 0
    doctorDraft.doctor_id = ''
    doctorDraft.username = ''
    doctorDraft.password = ''
    doctorDraft.email = ''
    doctorDraft.full_name = ''
    doctorDraft.department_id = ''
    doctorDraft.title = ''
    doctorDraft.introduction = ''
    doctorDraft.phone = ''
  }
  resetDoctorTouched()
  doctorModalOpen.value = true
}

const openDepartmentModal = (department?: Department): void => {
  // 绉戝鍚仠鍜屽尰鐢熺瓫閫夊己鐩稿叧锛屽洜姝ょ瀹ゅ脊绐楀叧闂悗浼氬悓姝ュ埛鏂板尰鐢熷垪琛ㄣ€?
  if (department) {
    departmentDraft.id = department.id
    departmentDraft.name = department.name
    departmentDraft.description = department.description || ''
    departmentDraft.sort_order = department.sort_order
  } else {
    departmentDraft.id = 0
    departmentDraft.name = ''
    departmentDraft.description = ''
    departmentDraft.sort_order = 0
  }
  departmentModalOpen.value = true
}

const submitDoctor = async (): Promise<void> => {
  resetMessages()
  touchAllDoctorFields()
  const validationMessage = validateDoctorFormDraft(doctorDraft)
  if (validationMessage) {
    errorMessage.value = validationMessage
    return
  }
  actionLoading.value = true
  try {
    // 鍚屼竴濂楄〃鍗曞悓鏃跺鐞嗘柊澧炲拰缂栬緫锛岀紪杈戝満鏅笉鍐嶆彁浜よ处鍙枫€佸瘑鐮佺瓑鍒涘缓瀛楁銆?
    if (doctorDraft.id) {
      await doctorService.update(doctorDraft.id, {
        full_name: doctorDraft.full_name,
        email: doctorDraft.email,
        phone: doctorDraft.phone,
        department_id: Number(doctorDraft.department_id),
        title: doctorDraft.title,
        introduction: doctorDraft.introduction
      })
      successMessage.value = '医生信息已更新'
    } else {
      await doctorService.create({
        doctor_id: doctorDraft.doctor_id,
        username: doctorDraft.username,
        password: doctorDraft.password,
        email: doctorDraft.email,
        full_name: doctorDraft.full_name,
        department_id: Number(doctorDraft.department_id),
        title: doctorDraft.title,
        introduction: doctorDraft.introduction,
        phone: doctorDraft.phone
      })
      successMessage.value = '医生已创建'
    }
    doctorModalOpen.value = false
    await loadDoctors()
  } catch (error) {
    errorMessage.value = resolveValidationError(error, '保存医生失败')
  } finally {
    actionLoading.value = false
  }
}

const toggleDoctorStatus = async (doctor: Doctor): Promise<void> => {
  // 绂佺敤鍖荤敓璐﹀彿鍚庝繚鐣欏巻鍙查绾﹀拰璇婄枟璁板綍锛屽彧褰卞搷鍚庣画鐧诲綍涓庢帓鐝娇鐢ㄣ€?
  resetMessages()
  try {
    await doctorService.updateStatus(doctor.id, !doctor.is_active)
    successMessage.value = `医生账号已${doctor.is_active ? '禁用' : '启用'}`
    await loadDoctors()
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '更新医生状态失败'
  }
}

const submitDepartment = async (): Promise<void> => {
  resetMessages()
  actionLoading.value = true
  try {
    // 绉戝鍚嶇О鍜屾帓搴忔洿鏂板悗锛岄渶瑕佸悓姝ュ埛鏂板尰鐢熷垪琛ㄤ腑鐨勭瀹ゅ睍绀恒€?
    if (departmentDraft.id) {
      await departmentService.update(departmentDraft.id, {
        name: departmentDraft.name,
        description: departmentDraft.description || undefined,
        sort_order: departmentDraft.sort_order
      })
      successMessage.value = '科室信息已更新'
    } else {
      await departmentService.create({
        name: departmentDraft.name,
        description: departmentDraft.description || undefined,
        sort_order: departmentDraft.sort_order
      })
      successMessage.value = '科室已创建'
    }
    departmentModalOpen.value = false
    await Promise.all([loadDepartments(), loadDoctors()])
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '淇濆瓨绉戝澶辫触'
  } finally {
    actionLoading.value = false
  }
}

const toggleDepartmentStatus = async (department: Department): Promise<void> => {
  // 绉戝鐘舵€佸彉鍖栦細褰卞搷鍖荤敓绛涢€夊拰鍏紑鐩綍锛屽洜姝ゆ垚鍔熷悗鍚屾椂鍒锋柊涓や釜鍒楄〃銆?
  resetMessages()
  try {
    await departmentService.updateStatus(department.id, !department.is_active)
    successMessage.value = `科室已${department.is_active ? '禁用' : '启用'}`
    await Promise.all([loadDepartments(), loadDoctors()])
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '更新科室状态失败'
  }
}

onMounted(async () => {
  await Promise.all([loadDepartments(), loadDoctors()])
})
</script>

<style scoped>
.dashboard-muted {
  color: var(--muted);
  margin: 8px 0 0;
}

.panel-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
}

.action-stack {
  display: grid;
  gap: 8px;
}
</style>


