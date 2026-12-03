package com.smpn2wanadadi.sihadir.ui.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.smpn2wanadadi.sihadir.databinding.FragmentAdminResetPasswordBinding
import com.smpn2wanadadi.sihadir.ui.adapter.ResetPasswordAdapter
import com.smpn2wanadadi.sihadir.viewmodel.MainViewModel

class AdminResetPasswordFragment : Fragment() {

    private var _binding: FragmentAdminResetPasswordBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()

    private lateinit var adapter: ResetPasswordAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminResetPasswordBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        com.smpn2wanadadi.sihadir.util.InsetUtil.applyStatusBarPadding(binding.appBarLayout)

        binding.toolbar.setNavigationOnClickListener {
            parentFragmentManager.popBackStack()
        }

        adapter = ResetPasswordAdapter(
            requests = emptyList(),
            onSelesaikanClick = { req ->
                viewModel.selesaikanResetPasswordRequest(req.id)
                Toast.makeText(requireContext(), "Permintaan untuk ${req.nisOrEmail} ditandai selesai", Toast.LENGTH_SHORT).show()
            }
        )
        binding.rvResetRequests.layoutManager = LinearLayoutManager(requireContext())
        binding.rvResetRequests.adapter = adapter

        viewModel.muatResetPasswordRequests()
        viewModel.resetRequests.observe(viewLifecycleOwner) { list ->
            adapter.updateData(list)
            binding.tvEmptyReset.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
